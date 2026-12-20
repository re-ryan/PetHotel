package br.edu.infnet.pethotel.repositorio;

public record FotoAnuncioResumo(
		Long id,
		Long idAnuncio,
		String descricaoAlternativa,
		int ordem) {
}
