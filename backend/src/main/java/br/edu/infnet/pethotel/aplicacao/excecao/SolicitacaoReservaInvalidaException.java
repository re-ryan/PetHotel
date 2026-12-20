package br.edu.infnet.pethotel.aplicacao.excecao;

public class SolicitacaoReservaInvalidaException extends RuntimeException {

	public SolicitacaoReservaInvalidaException(String mensagem) {
		super(mensagem);
	}
}
