package br.edu.infnet.pethotel.aplicacao.excecao;

public class LimiteFotosAnuncioException extends RuntimeException {

	public LimiteFotosAnuncioException() {
		super("Cada anúncio pode possuir no máximo cinco fotografias.");
	}
}
