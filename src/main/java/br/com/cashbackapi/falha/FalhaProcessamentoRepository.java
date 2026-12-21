package br.com.cashbackapi.falha;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FalhaProcessamentoRepository extends JpaRepository<FalhaProcessamento, UUID> {

	List<FalhaProcessamento> findByStatusOrderByCriadoEm(StatusFalha status);

	@Modifying
	@Query(nativeQuery = true, value = """
			UPDATE falha_processamento
			SET status = 'REPROCESSADA',
			    reprocessado_em = :agora
			WHERE id = :id
			  AND status = 'PENDENTE'
			""")
	int marcarComoReprocessada(@Param("id") UUID id, @Param("agora") Instant agora);

}
