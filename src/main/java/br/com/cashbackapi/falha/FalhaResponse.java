package br.com.cashbackapi.falha;

import java.time.Instant;
import java.util.UUID;

public record FalhaResponse(
		UUID id,
		String topicoOriginal,
		String chave,
		String payload,
		String motivo,
		Instant criadoEm) {

	public static FalhaResponse de(FalhaProcessamento falha) {
		return new FalhaResponse(
				falha.getId(),
				falha.getTopicoOriginal(),
				falha.getChave(),
				falha.getPayload(),
				falha.getMotivo(),
				falha.getCriadoEm());
	}

}
