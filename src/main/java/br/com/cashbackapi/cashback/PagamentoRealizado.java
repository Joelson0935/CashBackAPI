package br.com.cashbackapi.cashback;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

public record PagamentoRealizado(
		UUID eventId,
		UUID pagamentoId,
		UUID contaId,
		BigDecimal valor,
		Instant ocorridoEm) {

	public void validar() {
		if (Stream.of(eventId, pagamentoId, contaId, valor).anyMatch(campo -> campo == null)) {
			throw new EventoInvalidoException("Evento sem eventId, pagamentoId, contaId ou valor");
		}
		if (valor.signum() <= 0) {
			throw new EventoInvalidoException("Valor do pagamento deve ser maior que zero");
		}
		if (valor.stripTrailingZeros().scale() > 2) {
			throw new EventoInvalidoException("Valor do pagamento com fração de centavo");
		}
	}

}
