package br.com.cashbackapi.cashback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import br.com.cashbackapi.carteira.CarteiraRepository;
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

	@Test
	void deveCreditarCashbackAoReceberPagamentoRealizado() {
		UUID contaId = UUID.randomUUID();
		String evento = """
				{
				  "eventId": "%s",
				  "pagamentoId": "%s",
				  "contaId": "%s",
				  "valor": 10.49,
				  "ocorridoEm": "2026-12-21T13:00:00.123456Z"
				}
				""".formatted(UUID.randomUUID(), UUID.randomUUID(), contaId);

		kafkaTemplate.send("pagamento-realizado", contaId.toString(), evento);

		await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
				assertThat(carteiraRepository.findById(contaId))
						.hasValueSatisfying(carteira -> assertThat(carteira.getSaldo()).isEqualByComparingTo("0.21")));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class TopicoDeTeste {

		@Bean
		NewTopic pagamentoRealizado() {
			return TopicBuilder.name("pagamento-realizado").partitions(3).replicas(1).build();
		}

	}

}
