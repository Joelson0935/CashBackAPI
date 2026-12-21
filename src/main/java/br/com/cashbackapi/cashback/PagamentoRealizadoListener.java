package br.com.cashbackapi.cashback;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class PagamentoRealizadoListener {

	private final CashbackService cashbackService;

	private final JsonMapper jsonMapper;

	@KafkaListener(topics = "pagamento-realizado", groupId = "cashback")
	public void receber(String mensagem) {
		PagamentoRealizado pagamento = jsonMapper.readValue(mensagem, PagamentoRealizado.class);
		cashbackService.creditar(pagamento);
	}

}
