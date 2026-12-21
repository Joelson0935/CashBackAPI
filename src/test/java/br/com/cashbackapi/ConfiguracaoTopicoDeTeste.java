package br.com.cashbackapi;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@TestConfiguration(proxyBeanMethods = false)
public class ConfiguracaoTopicoDeTeste {

	@Bean
	NewTopic pagamentoRealizado() {
		return TopicBuilder.name("pagamento-realizado").partitions(3).replicas(1).build();
	}

}
