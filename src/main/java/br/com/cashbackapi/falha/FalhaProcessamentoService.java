package br.com.cashbackapi.falha;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FalhaProcessamentoService {

	private final FalhaProcessamentoRepository falhaProcessamentoRepository;

	private final KafkaTemplate<String, String> kafkaTemplate;

	@Transactional
	public void registrar(String topicoOriginal, String chave, String payload, String motivo) {
		falhaProcessamentoRepository.save(new FalhaProcessamento(topicoOriginal, chave, payload, motivo));
	}

	@Transactional(readOnly = true)
	public List<FalhaProcessamento> listarPendentes() {
		return falhaProcessamentoRepository.findByStatusOrderByCriadoEm(StatusFalha.PENDENTE);
	}

	@Transactional
	public void reprocessar(UUID id) {
		FalhaProcessamento falha = falhaProcessamentoRepository.findById(id)
				.orElseThrow(() -> new FalhaNaoEncontradaException(id));
		boolean marcadaAgora = falhaProcessamentoRepository.marcarComoReprocessada(id, Instant.now().truncatedTo(ChronoUnit.MICROS)) == 1;
		if (!marcadaAgora) {
			throw new FalhaJaReprocessadaException(id);
		}
		kafkaTemplate.send(falha.getTopicoOriginal(), falha.getChave(), falha.getPayload()).join();
	}

}
