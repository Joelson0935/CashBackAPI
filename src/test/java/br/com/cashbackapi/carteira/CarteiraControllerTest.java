package br.com.cashbackapi.carteira;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import br.com.cashbackapi.cashback.CashbackService;
import br.com.cashbackapi.cashback.PagamentoRealizado;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@Import(ConfiguracaoTestcontainers.class)
@SpringBootTest
@AutoConfigureMockMvc
class CarteiraControllerTest {

	private final UUID contaId = UUID.randomUUID();

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CashbackService cashbackService;

	@Test
	void deveMostrarSaldoEExtratoDoMaisNovoParaOMaisAntigo() throws Exception {
		PagamentoRealizado primeiro = pagamentoDe("10.49");
		PagamentoRealizado segundo = pagamentoDe("100.00");
		cashbackService.creditar(primeiro);
		cashbackService.creditar(segundo);

		mockMvc.perform(get("/carteiras/{contaId}", contaId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contaId").value(contaId.toString()))
				.andExpect(jsonPath("$.saldoCashback").value(2.21))
				.andExpect(jsonPath("$.atualizadoEm").isNotEmpty())
				.andExpect(jsonPath("$.lancamentos.length()").value(2))
				.andExpect(jsonPath("$.lancamentos[0].pagamentoId").value(segundo.pagamentoId().toString()))
				.andExpect(jsonPath("$.lancamentos[0].valorPagamento").value(100.00))
				.andExpect(jsonPath("$.lancamentos[0].valorCashback").value(2.00))
				.andExpect(jsonPath("$.lancamentos[1].pagamentoId").value(primeiro.pagamentoId().toString()))
				.andExpect(jsonPath("$.lancamentos[1].valorCashback").value(0.21));
	}

	@Test
	void naoDeveRepetirNoExtratoEventoRecebidoDuasVezes() throws Exception {
		PagamentoRealizado pagamento = pagamentoDe("100.00");
		cashbackService.creditar(pagamento);
		cashbackService.creditar(pagamento);

		mockMvc.perform(get("/carteiras/{contaId}", contaId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.saldoCashback").value(2.00))
				.andExpect(jsonPath("$.lancamentos.length()").value(1));
	}

	@Test
	void deveResponderNaoEncontradaParaContaSemCashback() throws Exception {
		mockMvc.perform(get("/carteiras/{contaId}", contaId))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Carteira não encontrada"));
	}

	@Test
	void deveRecusarContaQueNaoEUuid() throws Exception {
		mockMvc.perform(get("/carteiras/{contaId}", "123"))
				.andExpect(status().isBadRequest());
	}

	private PagamentoRealizado pagamentoDe(String valor) {
		return new PagamentoRealizado(UUID.randomUUID(), UUID.randomUUID(), contaId, new BigDecimal(valor), Instant.now());
	}

}
