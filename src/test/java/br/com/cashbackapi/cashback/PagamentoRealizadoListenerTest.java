package br.com.cashbackapi.cashback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import br.com.cashbackapi.carteira.Carteira;
import br.com.cashbackapi.carteira.CarteiraRepository;
import br.com.cashbackapi.carteira.LancamentoCashbackRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;

@Import({ ConfiguracaoTestcontainers.class, PagamentoRealizadoListenerTest.TopicoDeTeste.class })
@SpringBootTest
class PagamentoRealizadoListenerTest {

	@Autowired
	private KafkaTemplate<String, String> kafkaTemplate;

	@Autowired
	private CarteiraRepository carteiraRepository;

	@Autowired
	private LancamentoCashbackRepository lancamentoCashbackRepository;

	@Test
	void deveCreditarCashbackAoReceberPagamentoRealizado() {
		UUID contaId = UUID.randomUUID();

		publicar(contaId, UUID.randomUUID(), "10.49");

		await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(saldoDa(contaId)).isEqualByComparingTo("0.21"));
	}

	@Test
	void deveIgnorarMensagemRepetida() {
		UUID contaId = UUID.randomUUID();
		UUID eventoRepetido = UUID.randomUUID();
		UUID ultimoEvento = UUID.randomUUID();

		publicar(contaId, eventoRepetido, "10.49");
		publicar(contaId, eventoRepetido, "10.49");
		publicar(contaId, ultimoEvento, "100.00");

		await().atMost(Duration.ofSeconds(30))
				.until(() -> lancamentoCashbackRepository.findByEventId(ultimoEvento).isPresent());
		assertThat(saldoDa(contaId)).isEqualByComparingTo("2.21");
	}

	private void publicar(UUID contaId, UUID eventId, String valor) {
		String evento = """
				{
				  "eventId": "%s",
				  "pagamentoId": "%s",
				  "contaId": "%s",
				  "valor": %s,
				  "ocorridoEm": "2026-12-21T13:00:00.123456Z"
				}
				""".formatted(eventId, UUID.randomUUID(), contaId, valor);
		kafkaTemplate.send("pagamento-realizado", contaId.toString(), evento).join();
	}

	private BigDecimal saldoDa(UUID contaId) {
		return carteiraRepository.findById(contaId).map(Carteira::getSaldo).orElse(BigDecimal.ZERO);
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class TopicoDeTeste {

		@Bean
		NewTopic pagamentoRealizado() {
			return TopicBuilder.name("pagamento-realizado").partitions(3).replicas(1).build();
		}

	}

}
