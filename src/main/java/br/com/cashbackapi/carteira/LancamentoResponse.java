package br.com.cashbackapi.carteira;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LancamentoResponse(
		@Schema(description = "Pagamento que gerou o cashback", example = "2191b336-3d47-40f8-8ccb-b362249e3889")
		UUID pagamentoId,

		@Schema(description = "Valor pago em reais", example = "10.50")
		BigDecimal valorPagamento,

		@Schema(description = "Cashback recebido (2% do pagamento)", example = "0.21")
		BigDecimal valorCashback,

		@Schema(description = "Data e hora do crédito, em UTC", example = "2026-12-20T15:30:07.120511Z")
		Instant criadoEm) {

	public static LancamentoResponse de(LancamentoCashback lancamento) {
		return new LancamentoResponse(
				lancamento.getPagamentoId(),
				lancamento.getValorPagamento(),
				lancamento.getValorCashback(),
				lancamento.getCriadoEm());
	}

}
