package br.com.cashbackapi.carteira;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LancamentoCashbackRepository extends JpaRepository<LancamentoCashback, UUID> {

	Optional<LancamentoCashback> findByEventId(UUID eventId);

	List<LancamentoCashback> findByContaIdOrderByCriadoEmDesc(UUID contaId);

	@Modifying
	@Query(nativeQuery = true, value = """
			INSERT INTO lancamento_cashback
			    (id, event_id, pagamento_id, conta_id, valor_pagamento, valor_cashback, criado_em)
			VALUES (
			    :#{#lancamento.id},
			    :#{#lancamento.eventId},
			    :#{#lancamento.pagamentoId},
			    :#{#lancamento.contaId},
			    :#{#lancamento.valorPagamento},
			    :#{#lancamento.valorCashback},
			    :#{#lancamento.criadoEm}
			)
			ON CONFLICT (event_id) DO NOTHING
			""")
	int inserirSeEventoForNovo(@Param("lancamento") LancamentoCashback lancamento);

}
