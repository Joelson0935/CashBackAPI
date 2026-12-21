package br.com.cashbackapi.falha;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import br.com.cashbackapi.ConfiguracaoTopicoDeTeste;
import br.com.cashbackapi.MensagensDoTopico;
import br.com.cashbackapi.carteira.Carteira;
import br.com.cashbackapi.carteira.CarteiraRepository;
import br.com.cashbackapi.cashback.CashbackService;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.CannotCreateTransactionException;

@Import({ ConfiguracaoTestcontainers.class, ConfiguracaoTopicoDeTeste.class })
@SpringBootTest
@AutoConfigureMockMvc
class ReprocessamentoDeFalhasTest {

	private static final String TOPICO = "pagamento-realizado";

	private static final Duration TEMPO_MAXIMO = Duration.ofSeconds(40);

	private final UUID contaId = UUID.randomUUID();

	@MockitoSpyBean
	private CashbackService cashbackService;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private KafkaTemplate<String, String> kafkaTemplate;

	@Autowired
	private ConsumerFactory<String, String> consumerFactory;

	@Autowired
	private CarteiraRepository carteiraRepository;

	@Autowired
	private FalhaProcessamentoRepository falhaProcessamentoRepository;

	@Test
	void deveRegistrarFalhaQuandoMensagemChegaNaDlt() throws Exception {
		String evento = eventoComValor("-10.49");

		publicar(evento);

		FalhaProcessamento falha = aguardarFalhaPendente();
		assertThat(falha.getTopicoOriginal()).isEqualTo(TOPICO);
		assertThat(falha.getPayload()).isEqualTo(evento);
		assertThat(falha.getMotivo()).contains("maior que zero");
		mockMvc.perform(get("/falhas"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.chave == '%s')].motivo", contaId).isNotEmpty());
	}

	@Test
	void deveCreditarAoReprocessarDepoisDeResolvidaACausa() throws Exception {
		doThrow(new CannotCreateTransactionException("banco fora do ar"))
				.when(cashbackService).creditar(argThat(pagamento -> contaId.equals(pagamento.contaId())));
		publicar(eventoComValor("10.49"));
		FalhaProcessamento falha = aguardarFalhaPendente();
		assertThat(falha.getTopicoOriginal()).isEqualTo(TOPICO);

		doCallRealMethod()
				.when(cashbackService).creditar(argThat(pagamento -> contaId.equals(pagamento.contaId())));
		mockMvc.perform(post("/falhas/{id}/reprocessar", falha.getId()))
				.andExpect(status().isAccepted());

		await().atMost(TEMPO_MAXIMO).untilAsserted(() -> assertThat(saldo()).isEqualByComparingTo("0.21"));
		assertThat(falhaProcessamentoRepository.findById(falha.getId()))
				.hasValueSatisfying(reprocessada -> {
					assertThat(reprocessada.getStatus()).isEqualTo(StatusFalha.REPROCESSADA);
					assertThat(reprocessada.getReprocessadoEm()).isNotNull();
				});
	}

	@Test
	void deveVoltarParaDltEventoInvalidoReprocessadoENaoReprocessarDuasVezes() throws Exception {
		publicar(eventoComValor("-10.49"));
		FalhaProcessamento falha = aguardarFalhaPendente();

		mockMvc.perform(post("/falhas/{id}/reprocessar", falha.getId()))
				.andExpect(status().isAccepted());

		await().atMost(TEMPO_MAXIMO).until(() -> falhasDaConta().stream()
				.anyMatch(nova -> !nova.getId().equals(falha.getId()) && nova.getStatus() == StatusFalha.PENDENTE));
		mockMvc.perform(post("/falhas/{id}/reprocessar", falha.getId()))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Falha já reprocessada"));
	}

	@Test
	void deveRecusarReprocessarFalhaInexistente() throws Exception {
		mockMvc.perform(post("/falhas/{id}/reprocessar", UUID.randomUUID()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Falha não encontrada"));
	}

	@Test
	void deveReprocessarUmaVezSoComPedidosAoMesmoTempo() throws Exception {
		FalhaProcessamento falha = falhaProcessamentoRepository.save(
				new FalhaProcessamento(TOPICO, contaId.toString(), eventoComValor("10.49"), "banco fora do ar"));
		int quantidade = 10;
		CyclicBarrier largada = new CyclicBarrier(quantidade);

		List<Integer> respostas;
		try (ExecutorService executor = Executors.newFixedThreadPool(quantidade)) {
			List<Future<Integer>> pedidos = executor.invokeAll(Collections.nCopies(quantidade, () -> {
				largada.await();
				return mockMvc.perform(post("/falhas/{id}/reprocessar", falha.getId())).andReturn().getResponse().getStatus();
			}));
			respostas = pedidos.stream().map(this::resultado).toList();
		}

		assertThat(respostas).containsOnlyOnce(202).containsOnly(202, 409);
		await().atMost(TEMPO_MAXIMO).untilAsserted(() -> assertThat(saldo()).isEqualByComparingTo("0.21"));
		assertThat(MensagensDoTopico.comChave(consumerFactory, TOPICO, contaId.toString())).hasSize(1);
	}

	private FalhaProcessamento aguardarFalhaPendente() {
		return await().atMost(TEMPO_MAXIMO).until(
				() -> falhasDaConta().stream().filter(falha -> falha.getStatus() == StatusFalha.PENDENTE).findFirst(),
				encontrada -> encontrada.isPresent())
				.orElseThrow();
	}

	private List<FalhaProcessamento> falhasDaConta() {
		return falhaProcessamentoRepository.findAll().stream()
				.filter(falha -> contaId.toString().equals(falha.getChave()))
				.toList();
	}

	private String eventoComValor(String valor) {
		return """
				{
				  "eventId": "%s",
				  "pagamentoId": "%s",
				  "contaId": "%s",
				  "valor": %s,
				  "ocorridoEm": "2026-12-21T13:00:00.123456Z"
				}
				""".formatted(UUID.randomUUID(), UUID.randomUUID(), contaId, valor);
	}

	private void publicar(String mensagem) {
		kafkaTemplate.send(TOPICO, contaId.toString(), mensagem).join();
	}

	private BigDecimal saldo() {
		return carteiraRepository.findById(contaId).map(Carteira::getSaldo).orElse(BigDecimal.ZERO);
	}

	private Integer resultado(Future<Integer> pedido) {
		try {
			return pedido.get();
		} catch (Exception erro) {
			throw new IllegalStateException(erro);
		}
	}

}
