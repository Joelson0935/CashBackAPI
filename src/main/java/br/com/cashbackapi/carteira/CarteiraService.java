package br.com.cashbackapi.carteira;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CarteiraService {

	private final CarteiraRepository carteiraRepository;

	private final LancamentoCashbackRepository lancamentoCashbackRepository;

	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public CarteiraResponse consultar(UUID contaId) {
		Carteira carteira = carteiraRepository.findById(contaId)
				.orElseThrow(() -> new CarteiraNaoEncontradaException(contaId));
		List<LancamentoCashback> lancamentos = lancamentoCashbackRepository.findByContaIdOrderByCriadoEmDesc(contaId);
		return CarteiraResponse.de(carteira, lancamentos);
	}

}
