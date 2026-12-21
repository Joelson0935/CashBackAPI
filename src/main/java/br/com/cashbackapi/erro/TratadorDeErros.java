package br.com.cashbackapi.erro;

import br.com.cashbackapi.carteira.CarteiraNaoEncontradaException;
import br.com.cashbackapi.falha.FalhaJaReprocessadaException;
import br.com.cashbackapi.falha.FalhaNaoEncontradaException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class TratadorDeErros {

	@ExceptionHandler
	public ProblemDetail tratarCarteiraNaoEncontrada(CarteiraNaoEncontradaException excecao) {
		ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
		problema.setTitle("Carteira não encontrada");
		problema.setDetail(excecao.getMessage());
		return problema;
	}

	@ExceptionHandler
	public ProblemDetail tratarFalhaNaoEncontrada(FalhaNaoEncontradaException excecao) {
		ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
		problema.setTitle("Falha não encontrada");
		problema.setDetail(excecao.getMessage());
		return problema;
	}

	@ExceptionHandler
	public ProblemDetail tratarFalhaJaReprocessada(FalhaJaReprocessadaException excecao) {
		ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.CONFLICT);
		problema.setTitle("Falha já reprocessada");
		problema.setDetail(excecao.getMessage());
		return problema;
	}

}
