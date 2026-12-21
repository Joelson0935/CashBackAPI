package br.com.cashbackapi.carteira;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LancamentoResponse(
		UUID pagamentoId,
		BigDecimal valorPagamento,
		BigDecimal valorCashback,
		Instant criadoEm) {

	public static LancamentoResponse de(LancamentoCashback lancamento) {
		return new LancamentoResponse(
				lancamento.getPagamentoId(),
				lancamento.getValorPagamento(),
				lancamento.getValorCashback(),
				lancamento.getCriadoEm());
	}

}
