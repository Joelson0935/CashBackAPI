package br.com.cashbackapi;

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
import org.springframework.kafka.core.ConsumerFactory;

public final class MensagensDoTopico {

	private MensagensDoTopico() {
	}

	public static List<ConsumerRecord<String, String>> comChave(ConsumerFactory<String, String> consumerFactory, String topico, String chave) {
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
					if (chave.equals(mensagem.key())) {
						mensagens.add(mensagem);
					}
				}
			}
		}
		return mensagens;
	}

}
