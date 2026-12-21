package br.edu.infnet.pethotel.aplicacao.excecao;

public class TokenRecuperacaoSenhaInvalidoException extends RuntimeException {

	public TokenRecuperacaoSenhaInvalidoException() {
		super("O link de recuperação é inválido ou expirou.");
	}
}
