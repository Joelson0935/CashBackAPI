package br.com.cashbackapi.cashback;

import br.com.cashbackapi.carteira.CarteiraRepository;
import br.com.cashbackapi.carteira.LancamentoCashback;
import br.com.cashbackapi.carteira.LancamentoCashbackRepository;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CashbackService {

	private final CalculadoraCashback calculadoraCashback;

	private final LancamentoCashbackRepository lancamentoCashbackRepository;

	private final CarteiraRepository carteiraRepository;

	@Transactional
	public void creditar(PagamentoRealizado pagamento) {
		BigDecimal valorCashback = calculadoraCashback.calcular(pagamento.valor());
		LancamentoCashback lancamento = new LancamentoCashback(
				pagamento.eventId(),
				pagamento.pagamentoId(),
				pagamento.contaId(),
				pagamento.valor(),
				valorCashback);
		lancamentoCashbackRepository.save(lancamento);
		carteiraRepository.somarAoSaldo(lancamento.getContaId(), valorCashback, lancamento.getCriadoEm());
	}

}
