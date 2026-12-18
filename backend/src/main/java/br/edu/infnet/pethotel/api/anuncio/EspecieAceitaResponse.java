package br.edu.infnet.pethotel.api.anuncio;

import br.edu.infnet.pethotel.modelo.Especie;

public record EspecieAceitaResponse(Long id, String nome) {

	public static EspecieAceitaResponse de(Especie especie) {
		return new EspecieAceitaResponse(especie.getId(), especie.getNome());
	}
}
