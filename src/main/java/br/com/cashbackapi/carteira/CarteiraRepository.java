package br.com.cashbackapi.carteira;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CarteiraRepository extends JpaRepository<Carteira, UUID> {

	@Modifying
	@Query(nativeQuery = true, value = """
			INSERT INTO carteira (conta_id, saldo, atualizado_em)
			VALUES (:contaId, :valor, :agora)
			ON CONFLICT (conta_id) DO UPDATE
			SET saldo = carteira.saldo + EXCLUDED.saldo,
			    atualizado_em = EXCLUDED.atualizado_em
			""")
	void somarAoSaldo(
			@Param("contaId") UUID contaId,
			@Param("valor") BigDecimal valor,
			@Param("agora") Instant agora);

}
