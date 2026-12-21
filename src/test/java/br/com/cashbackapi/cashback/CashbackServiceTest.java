package br.com.cashbackapi.cashback;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import br.com.cashbackapi.carteira.CarteiraRepository;
import br.com.cashbackapi.carteira.LancamentoCashbackRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(ConfiguracaoTestcontainers.class)
@SpringBootTest
class CashbackServiceTest {

	private final UUID contaId = UUID.randomUUID();

	@Autowired
	private CashbackService cashbackService;

	@Autowired
	private CarteiraRepository carteiraRepository;

	@Autowired
	private LancamentoCashbackRepository lancamentoCashbackRepository;

	@Test
	void deveCriarCarteiraNoPrimeiroCredito() {
		PagamentoRealizado pagamento = pagamentoDe("10.49");

		cashbackService.creditar(pagamento);

		assertThat(saldoDaConta()).isEqualByComparingTo("0.21");
		assertThat(lancamentoCashbackRepository.findAll())
				.filteredOn(lancamento -> lancamento.getEventId().equals(pagamento.eventId()))
				.singleElement()
				.satisfies(lancamento -> {
					assertThat(lancamento.getPagamentoId()).isEqualTo(pagamento.pagamentoId());
					assertThat(lancamento.getValorPagamento()).isEqualByComparingTo("10.49");
					assertThat(lancamento.getValorCashback()).isEqualByComparingTo("0.21");
				});
	}

	@Test
	void deveSomarAoSaldoNosCreditosSeguintes() {
		cashbackService.creditar(pagamentoDe("100.00"));
		cashbackService.creditar(pagamentoDe("50.00"));

		assertThat(saldoDaConta()).isEqualByComparingTo("3.00");
	}

	@Test
	void naoDevePerderCreditosSimultaneos() throws Exception {
		executarAoMesmoTempo(20, () -> cashbackService.creditar(pagamentoDe("100.00")));

		assertThat(saldoDaConta()).isEqualByComparingTo("40.00");
	}

	@Test
	void naoDeveCreditarDuasVezesOMesmoEvento() {
		PagamentoRealizado pagamento = pagamentoDe("100.00");

		cashbackService.creditar(pagamento);
		cashbackService.creditar(pagamento);

		assertThat(saldoDaConta()).isEqualByComparingTo("2.00");
		assertThat(lancamentosDaConta()).isOne();
	}

	@Test
	void naoDeveCreditarDuasVezesOMesmoEventoRecebidoAoMesmoTempo() throws Exception {
		PagamentoRealizado pagamento = pagamentoDe("100.00");

		executarAoMesmoTempo(10, () -> cashbackService.creditar(pagamento));

		assertThat(saldoDaConta()).isEqualByComparingTo("2.00");
		assertThat(lancamentosDaConta()).isOne();
	}

	private void executarAoMesmoTempo(int quantidade, Runnable tarefa) throws Exception {
		CyclicBarrier largada = new CyclicBarrier(quantidade);
		try (ExecutorService executor = Executors.newFixedThreadPool(quantidade)) {
			for (Future<Object> execucao : executor.invokeAll(Collections.nCopies(quantidade, () -> {
				largada.await();
				tarefa.run();
				return null;
			}))) {
				execucao.get();
			}
		}
	}

	private long lancamentosDaConta() {
		return lancamentoCashbackRepository.findAll().stream()
				.filter(lancamento -> lancamento.getContaId().equals(contaId))
				.count();
	}

	private PagamentoRealizado pagamentoDe(String valor) {
		return new PagamentoRealizado(
				UUID.randomUUID(),
				UUID.randomUUID(),
				contaId,
				new BigDecimal(valor),
				Instant.now());
	}

	private BigDecimal saldoDaConta() {
		return carteiraRepository.findById(contaId).orElseThrow().getSaldo();
	}

}
