package br.com.cashbackapi.falha;

import java.util.UUID;

public class FalhaNaoEncontradaException extends RuntimeException {

	public FalhaNaoEncontradaException(UUID id) {
		super("Falha " + id + " não encontrada");
	}

}
