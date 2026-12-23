package br.com.cashbackapi.documentacao;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracaoSwagger {

	private static final String DESCRICAO = """
			**Serviço de cashback do PayFlow.** Consome os pagamentos pelo Kafka e credita 2% de cashback na carteira da conta.

			O PayFlow tem dois serviços:

			1. **PayFlowAPI (porta 8080):** recebe o pagamento e publica o evento `pagamento-realizado`.
			2. **CashBackAPI (este, porta 8081):** consome o evento e credita o cashback.

			O cashback não é criado por aqui: ele nasce do evento. Crie um pagamento na PayFlowAPI e consulte a carteira da mesma `contaId`.
			""";

	@Bean
	public OpenAPI documentacaoDaApi() {
		return new OpenAPI().info(new Info()
				.title("CashBackAPI - Cashback")
				.version("1.0")
				.description(DESCRICAO));
	}

}
