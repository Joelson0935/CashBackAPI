package br.com.cashbackapi.carteira;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.cashbackapi.ConfiguracaoTestcontainers;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@Import(ConfiguracaoTestcontainers.class)
@DataJpaTest
class CarteiraRepositoryTest {

	@Autowired
	private CarteiraRepository carteiraRepository;

	@Autowired
	private EntityManager entityManager;

	@Test
	void deveCriarCarteiraComSaldoZerado() {
		UUID contaId = UUID.randomUUID();
		Carteira carteira = new Carteira(contaId);

		carteiraRepository.saveAndFlush(carteira);
		entityManager.clear();

		Carteira recuperada = carteiraRepository.findById(contaId).orElseThrow();
		assertThat(recuperada.getSaldo()).isEqualByComparingTo("0.00");
		assertThat(recuperada.getAtualizadoEm()).isEqualTo(carteira.getAtualizadoEm());
	}

	@Test
	void deveRecusarSaldoNegativo() {
		UUID contaId = UUID.randomUUID();
		carteiraRepository.saveAndFlush(new Carteira(contaId));

		assertThatThrownBy(() -> entityManager
				.createNativeQuery("UPDATE carteira SET saldo = -0.01 WHERE conta_id = :contaId")
				.setParameter("contaId", contaId)
				.executeUpdate())
				.isInstanceOf(PersistenceException.class)
				.hasMessageContaining("carteira_saldo_check");
	}

}
