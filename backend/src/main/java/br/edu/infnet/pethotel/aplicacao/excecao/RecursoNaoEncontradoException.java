package br.edu.infnet.pethotel.aplicacao.excecao;

public class RecursoNaoEncontradoException extends RuntimeException {

	public RecursoNaoEncontradoException(String recurso, Long id) {
		super("Não foi possível encontrar %s com id %d.".formatted(recurso, id));
	}
}
