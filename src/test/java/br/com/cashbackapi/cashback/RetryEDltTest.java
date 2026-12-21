package br.com.cashbackapi.cashback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import br.com.cashbackapi.ConfiguracaoTopicoDeTeste;
import br.com.cashbackapi.carteira.Carteira;
import br.com.cashbackapi.carteira.CarteiraRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.hibernate.TransactionException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.CannotCreateTransactionException;

@Import({ ConfiguracaoTestcontainers.class, ConfiguracaoTopicoDeTeste.class })
@SpringBootTest
class RetryEDltTest {

	private static final String TOPICO = "pagamento-realizado";

	private static final Duration TEMPO_MAXIMO = Duration.ofSeconds(40);

	private final UUID contaId = UUID.randomUUID();

	@MockitoSpyBean
	private CashbackService cashbackService;

	@Autowired
	private KafkaTemplate<String, String> kafkaTemplate;

	@Autowired
	private ConsumerFactory<String, String> consumerFactory;

	@Autowired
	private CarteiraRepository carteiraRepository;

	@Test
	void deveCreditarDepoisDeFalhasTemporarias() {
		RuntimeException bancoForaDoAr = new CannotCreateTransactionException("banco fora do ar");
		doThrow(bancoForaDoAr).doThrow(bancoForaDoAr).doCallRealMethod()
				.when(cashbackService).creditar(argThat(pagamento -> contaId.equals(pagamento.contaId())));

		publicar(eventoComValor("10.49"));

		await().atMost(TEMPO_MAXIMO).untilAsserted(() -> assertThat(saldo()).isEqualByComparingTo("0.21"));
		assertThat(chegouEm(TOPICO + "-retry-0")).isTrue();
		assertThat(chegouEm(TOPICO + "-retry-1")).isTrue();
		assertThat(chegouEm(TOPICO + "-retry-2")).isFalse();
		assertThat(chegouEm(TOPICO + "-dlt")).isFalse();
	}

	@Test
	void deveEnviarParaDltDepoisDeEsgotarAsTentativas() {
		doThrow(new CannotCreateTransactionException("banco fora do ar"))
				.when(cashbackService).creditar(argThat(pagamento -> contaId.equals(pagamento.contaId())));

		publicar(eventoComValor("10.49"));

		await().atMost(TEMPO_MAXIMO).until(() -> chegouEm(TOPICO + "-dlt"));
		assertThat(chegouEm(TOPICO + "-retry-2")).isTrue();
		assertThat(motivoNaDlt()).contains("banco fora do ar");
		assertThat(saldo()).isEqualByComparingTo("0.00");
	}

	@Test
	void deveTentarDeNovoQuandoAConexaoCaiNoMeioDaTransacao() {
		RuntimeException conexaoCaiu = new JpaSystemException(new TransactionException(
				"Unable to rollback against JDBC Connection", new SQLException("Connection is closed")));
		doThrow(conexaoCaiu).doCallRealMethod()
				.when(cashbackService).creditar(argThat(pagamento -> contaId.equals(pagamento.contaId())));

		publicar(eventoComValor("10.49"));

		await().atMost(TEMPO_MAXIMO).untilAsserted(() -> assertThat(saldo()).isEqualByComparingTo("0.21"));
		assertThat(chegouEm(TOPICO + "-retry-0")).isTrue();
		assertThat(chegouEm(TOPICO + "-dlt")).isFalse();
	}

	@Test
	void deveEnviarDiretoParaDltErroInesperado() {
		doThrow(new IllegalStateException("bug no código"))
				.when(cashbackService).creditar(argThat(pagamento -> contaId.equals(pagamento.contaId())));

		publicar(eventoComValor("10.49"));

		await().atMost(TEMPO_MAXIMO).until(() -> chegouEm(TOPICO + "-dlt"));
		assertThat(chegouEm(TOPICO + "-retry-0")).isFalse();
		assertThat(motivoNaDlt()).contains("bug no código");
	}

	@Test
	void deveEnviarDiretoParaDltEventoComValorInvalido() {
		publicar(eventoComValor("-10.49"));

		await().atMost(TEMPO_MAXIMO).until(() -> chegouEm(TOPICO + "-dlt"));
		assertThat(chegouEm(TOPICO + "-retry-0")).isFalse();
		assertThat(motivoNaDlt()).contains("maior que zero");
	}

	@Test
	void deveEnviarDiretoParaDltMensagemQueNaoEJson() {
		publicar("isto não é um evento");

		await().atMost(TEMPO_MAXIMO).until(() -> chegouEm(TOPICO + "-dlt"));
		assertThat(chegouEm(TOPICO + "-retry-0")).isFalse();
		assertThat(motivoNaDlt()).contains("não é um PagamentoRealizado válido");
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

	private boolean chegouEm(String topico) {
		return !mensagensDaContaEm(topico).isEmpty();
	}

	private String motivoNaDlt() {
		Header motivo = mensagensDaContaEm(TOPICO + "-dlt").getFirst()
				.headers().lastHeader(KafkaHeaders.EXCEPTION_MESSAGE);
		return new String(motivo.value(), StandardCharsets.UTF_8);
	}

	private List<ConsumerRecord<String, String>> mensagensDaContaEm(String topico) {
		Properties desdeOInicio = new Properties();
		desdeOInicio.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		List<ConsumerRecord<String, String>> mensagens = new ArrayList<>();
		try (Consumer<String, String> consumer = consumerFactory.createConsumer(UUID.randomUUID().toString(), null, null, desdeOInicio)) {
			List<TopicPartition> particoes = consumer.partitionsFor(topico).stream()
					.map(info -> new TopicPartition(info.topic(), info.partition()))
					.toList();
			consumer.assign(particoes);
			Map<TopicPartition, Long> fim = consumer.endOffsets(particoes);
			while (particoes.stream().anyMatch(particao -> consumer.position(particao) < fim.get(particao))) {
				for (ConsumerRecord<String, String> mensagem : consumer.poll(Duration.ofMillis(200))) {
					if (contaId.toString().equals(mensagem.key())) {
						mensagens.add(mensagem);
					}
				}
			}
		}
		return mensagens;
	}

}
