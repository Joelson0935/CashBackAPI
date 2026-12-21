package br.com.cashbackapi.cashback;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PagamentoRealizado(
		UUID eventId,
		UUID pagamentoId,
		UUID contaId,
		BigDecimal valor,
		Instant ocorridoEm) {

}
