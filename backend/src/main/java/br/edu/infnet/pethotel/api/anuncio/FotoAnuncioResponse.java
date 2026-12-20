package br.edu.infnet.pethotel.api.anuncio;

import br.edu.infnet.pethotel.repositorio.FotoAnuncioResumo;

public record FotoAnuncioResponse(
		Long id,
		String descricaoAlternativa,
		int ordem,
		String urlConteudo) {

	public static FotoAnuncioResponse gerenciamento(FotoAnuncioResumo foto) {
		return new FotoAnuncioResponse(
				foto.id(),
				foto.descricaoAlternativa(),
				foto.ordem(),
				"/api/anuncios/%d/fotos/%d/conteudo".formatted(foto.idAnuncio(), foto.id()));
	}

	public static FotoAnuncioResponse catalogo(FotoAnuncioResumo foto) {
		return new FotoAnuncioResponse(
				foto.id(),
				foto.descricaoAlternativa(),
				foto.ordem(),
				"/api/catalogo/fotos/%d".formatted(foto.id()));
	}
}
