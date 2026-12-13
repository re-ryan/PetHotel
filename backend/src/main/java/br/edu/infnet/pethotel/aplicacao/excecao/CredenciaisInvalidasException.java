package br.edu.infnet.pethotel.aplicacao.excecao;

public class CredenciaisInvalidasException extends RuntimeException {

	public CredenciaisInvalidasException() {
		super("E-mail ou senha inválidos.");
	}
}
