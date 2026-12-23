package br.com.cashbackapi.carteira;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CarteiraResponse(
		@Schema(description = "Conta dona da carteira", example = "7b1e5a52-6c1b-4a7e-9f53-0d2f6a1c8e11")
		UUID contaId,

		@Schema(description = "Total de cashback acumulado em reais", example = "0.21")
		BigDecimal saldoCashback,

		@Schema(description = "Último crédito, em UTC", example = "2026-12-20T15:30:07.120511Z")
		Instant atualizadoEm,

		@Schema(description = "Cashbacks recebidos, do mais recente para o mais antigo")
		List<LancamentoResponse> lancamentos) {

	public static CarteiraResponse de(Carteira carteira, List<LancamentoCashback> lancamentos) {
		return new CarteiraResponse(
				carteira.getContaId(),
				carteira.getSaldo(),
				carteira.getAtualizadoEm(),
				lancamentos.stream().map(LancamentoResponse::de).toList());
	}

}
