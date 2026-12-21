package br.com.cashbackapi.carteira;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Carteira {

	@Id
	private UUID contaId;

	@Column(precision = 19, scale = 2)
	private BigDecimal saldo;

	private Instant atualizadoEm;

	public Carteira(UUID contaId) {
		this.contaId = contaId;
		this.saldo = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
		this.atualizadoEm = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
