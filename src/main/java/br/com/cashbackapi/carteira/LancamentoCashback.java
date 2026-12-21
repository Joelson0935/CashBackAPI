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
public class LancamentoCashback {

	@Id
	private UUID id;

	private UUID eventId;

	private UUID pagamentoId;

	private UUID contaId;

	@Column(precision = 19, scale = 2)
	private BigDecimal valorPagamento;

	@Column(precision = 19, scale = 2)
	private BigDecimal valorCashback;

	private Instant criadoEm;

	public LancamentoCashback(
			UUID eventId,
			UUID pagamentoId,
			UUID contaId,
			BigDecimal valorPagamento,
			BigDecimal valorCashback) {
		this.id = UUID.randomUUID();
		this.eventId = eventId;
		this.pagamentoId = pagamentoId;
		this.contaId = contaId;
		this.valorPagamento = valorPagamento.setScale(2, RoundingMode.UNNECESSARY);
		this.valorCashback = valorCashback.setScale(2, RoundingMode.UNNECESSARY);
		this.criadoEm = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
