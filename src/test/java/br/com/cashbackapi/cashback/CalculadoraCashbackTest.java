package br.com.cashbackapi.cashback;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculadoraCashbackTest {

	private final CalculadoraCashback calculadoraCashback = new CalculadoraCashback();

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			100.00 | 2.00
			10.49  | 0.21
			10.20  | 0.20
			0.25   | 0.00
			0.75   | 0.02
			0.01   | 0.00
			""")
	void deveCalcularDoisPorCentoComArredondamentoBancario(String valorPagamento, String cashbackEsperado) {
		BigDecimal cashback = calculadoraCashback.calcular(new BigDecimal(valorPagamento));

		assertThat(cashback).isEqualTo(new BigDecimal(cashbackEsperado));
	}

}
