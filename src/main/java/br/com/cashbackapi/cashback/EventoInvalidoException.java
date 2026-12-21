package br.com.cashbackapi.cashback;

public class EventoInvalidoException extends RuntimeException {

	public EventoInvalidoException(String motivo) {
		super(motivo);
	}

	public EventoInvalidoException(String motivo, Throwable causa) {
		super(motivo, causa);
	}

}
