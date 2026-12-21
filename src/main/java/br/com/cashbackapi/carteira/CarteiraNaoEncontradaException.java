package br.com.cashbackapi.carteira;

import java.util.UUID;

public class CarteiraNaoEncontradaException extends RuntimeException {

	public CarteiraNaoEncontradaException(UUID contaId) {
		super("Conta " + contaId + " ainda não recebeu cashback");
	}

}
