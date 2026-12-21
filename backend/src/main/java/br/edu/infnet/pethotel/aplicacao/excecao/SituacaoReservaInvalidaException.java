package br.edu.infnet.pethotel.aplicacao.excecao;

public class SituacaoReservaInvalidaException extends RuntimeException {

	public SituacaoReservaInvalidaException(String mensagem) {
		super(mensagem);
	}
}
