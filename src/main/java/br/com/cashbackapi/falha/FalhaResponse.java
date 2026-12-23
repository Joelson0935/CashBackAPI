package br.com.cashbackapi.falha;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

public record FalhaResponse(
		@Schema(description = "Identificador da falha", example = "c1a7b0de-2f4b-4b8e-9a55-3f0f1c7d9e10")
		UUID id,

		@Schema(description = "Tópico de onde o evento veio", example = "pagamento-realizado")
		String topicoOriginal,

		@Schema(description = "Chave da mensagem (contaId)", example = "7b1e5a52-6c1b-4a7e-9f53-0d2f6a1c8e11")
		String chave,

		@Schema(description = "Conteúdo original do evento", example = "{}")
		String payload,

		@Schema(description = "Por que o processamento falhou", example = "Evento inválido")
		String motivo,

		@Schema(description = "Data e hora da falha, em UTC", example = "2026-12-20T15:30:07.120511Z")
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
