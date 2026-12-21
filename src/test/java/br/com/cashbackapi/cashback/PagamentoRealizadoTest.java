package br.com.cashbackapi.cashback;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PagamentoRealizadoTest {

	@ParameterizedTest
	@ValueSource(strings = { "10.49", "10.5", "10.500" })
	void deveAceitarValorComAteDuasCasas(String valor) {
		assertThatCode(() -> pagamentoDe(new BigDecimal(valor)).validar()).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-10.50", "10.999" })
	void deveRecusarValorInvalido(String valor) {
		assertThatThrownBy(() -> pagamentoDe(new BigDecimal(valor)).validar())
				.isInstanceOf(EventoInvalidoException.class);
	}

	@Test
	void deveRecusarEventoSemValor() {
		assertThatThrownBy(() -> pagamentoDe(null).validar())
				.isInstanceOf(EventoInvalidoException.class);
	}

	private PagamentoRealizado pagamentoDe(BigDecimal valor) {
		return new PagamentoRealizado(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), valor, Instant.now());
	}

}
