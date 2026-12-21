package br.com.cashbackapi.carteira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@Import(ConfiguracaoTestcontainers.class)
@DataJpaTest
class LancamentoCashbackRepositoryTest {

	@Autowired
	private LancamentoCashbackRepository lancamentoCashbackRepository;

	@Autowired
	private EntityManager entityManager;

	@Test
	void deveSalvarERecuperarLancamento() {
		LancamentoCashback lancamento = novoLancamento(UUID.randomUUID(), "10.50", "0.21");

		lancamentoCashbackRepository.saveAndFlush(lancamento);
		entityManager.clear();

		LancamentoCashback recuperado = lancamentoCashbackRepository.findById(lancamento.getId()).orElseThrow();
		assertThat(recuperado.getEventId()).isEqualTo(lancamento.getEventId());
		assertThat(recuperado.getPagamentoId()).isEqualTo(lancamento.getPagamentoId());
		assertThat(recuperado.getContaId()).isEqualTo(lancamento.getContaId());
		assertThat(recuperado.getValorPagamento()).isEqualByComparingTo("10.50");
		assertThat(recuperado.getValorCashback()).isEqualByComparingTo("0.21");
		assertThat(recuperado.getCriadoEm()).isEqualTo(lancamento.getCriadoEm());
	}

	@Test
	void deveRecusarMesmoEventoDuasVezes() {
		UUID eventId = UUID.randomUUID();
		lancamentoCashbackRepository.saveAndFlush(novoLancamento(eventId, "10.50", "0.21"));

		assertThatThrownBy(() -> lancamentoCashbackRepository.saveAndFlush(novoLancamento(eventId, "10.50", "0.21")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void deveRecusarValorDePagamentoZerado() {
		LancamentoCashback lancamento = novoLancamento(UUID.randomUUID(), "0.00", "0.00");

		assertThatThrownBy(() -> lancamentoCashbackRepository.saveAndFlush(lancamento))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void deveRecusarCashbackNegativo() {
		LancamentoCashback lancamento = novoLancamento(UUID.randomUUID(), "10.50", "-0.21");

		assertThatThrownBy(() -> lancamentoCashbackRepository.saveAndFlush(lancamento))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void deveRecusarFracaoDeCentavo() {
		assertThatThrownBy(() -> novoLancamento(UUID.randomUUID(), "10.50", "0.2098"))
				.isInstanceOf(ArithmeticException.class);
	}

	private LancamentoCashback novoLancamento(UUID eventId, String valorPagamento, String valorCashback) {
		return new LancamentoCashback(
				eventId,
				UUID.randomUUID(),
				UUID.randomUUID(),
				new BigDecimal(valorPagamento),
				new BigDecimal(valorCashback));
	}

}
