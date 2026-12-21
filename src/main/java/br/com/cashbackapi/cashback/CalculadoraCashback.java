package br.com.cashbackapi.cashback;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

@Component
public class CalculadoraCashback {

	private static final BigDecimal PERCENTUAL_CASHBACK = new BigDecimal("0.02");

	public BigDecimal calcular(BigDecimal valorPagamento) {
		return valorPagamento.multiply(PERCENTUAL_CASHBACK).setScale(2, RoundingMode.HALF_EVEN);
	}

}
