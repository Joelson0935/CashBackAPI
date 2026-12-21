package br.com.cashbackapi.cashback;

import br.com.cashbackapi.falha.FalhaProcessamentoService;
import java.sql.SQLTransientException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.TransactionException;
import org.hibernate.exception.JDBCConnectionException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class PagamentoRealizadoListener {

	private final CashbackService cashbackService;

	private final FalhaProcessamentoService falhaProcessamentoService;

	private final JsonMapper jsonMapper;

	@RetryableTopic(
			attempts = "4",
			backOff = @BackOff(delay = 1000, multiplier = 2),
			numPartitions = "3",
			topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
			include = {
					CannotCreateTransactionException.class,
					JDBCConnectionException.class,
					SQLTransientException.class,
					TransientDataAccessException.class,
					TransactionException.class },
			traversingCauses = "true")
	@KafkaListener(topics = "pagamento-realizado", groupId = "cashback")
	public void receber(String mensagem) {
		PagamentoRealizado pagamento = lerEvento(mensagem);
		pagamento.validar();
		cashbackService.creditar(pagamento);
	}

	@DltHandler
	public void registrarFalha(
			String mensagem,
			@Header(KafkaHeaders.ORIGINAL_TOPIC) String topicoOriginal,
			@Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String chave,
			@Header(name = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String motivo) {
		log.error("Mensagem enviada para a DLT. Motivo: {}. Mensagem: {}", motivo, mensagem);
		falhaProcessamentoService.registrar(topicoOriginal, chave, mensagem, motivo);
	}

	private PagamentoRealizado lerEvento(String mensagem) {
		try {
			return jsonMapper.readValue(mensagem, PagamentoRealizado.class);
		} catch (JacksonException excecao) {
			throw new EventoInvalidoException("Mensagem não é um PagamentoRealizado válido", excecao);
		}
	}

}
