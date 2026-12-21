package br.com.cashbackapi.falha;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FalhaProcessamento {

	@Id
	private UUID id;

	private String topicoOriginal;

	private String chave;

	private String payload;

	private String motivo;

	@Enumerated(EnumType.STRING)
	private StatusFalha status;

	private Instant criadoEm;

	private Instant reprocessadoEm;

	public FalhaProcessamento(String topicoOriginal, String chave, String payload, String motivo) {
		this.id = UUID.randomUUID();
		this.topicoOriginal = topicoOriginal;
		this.chave = chave;
		this.payload = payload;
		this.motivo = motivo;
		this.status = StatusFalha.PENDENTE;
		this.criadoEm = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
