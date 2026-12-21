package br.com.cashbackapi.carteira;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CarteiraResponse(
		UUID contaId,
		BigDecimal saldoCashback,
		Instant atualizadoEm,
		List<LancamentoResponse> lancamentos) {

	public static CarteiraResponse de(Carteira carteira, List<LancamentoCashback> lancamentos) {
		return new CarteiraResponse(
				carteira.getContaId(),
				carteira.getSaldo(),
				carteira.getAtualizadoEm(),
				lancamentos.stream().map(LancamentoResponse::de).toList());
	}

}
