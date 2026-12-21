package br.com.cashbackapi.falha;

import java.util.UUID;

public class FalhaJaReprocessadaException extends RuntimeException {

	public FalhaJaReprocessadaException(UUID id) {
		super("Falha " + id + " já foi reprocessada");
	}

}
