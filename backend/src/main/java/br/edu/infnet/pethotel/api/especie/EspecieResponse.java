package br.edu.infnet.pethotel.api.especie;

import br.edu.infnet.pethotel.modelo.Especie;

public record EspecieResponse(Long id, String nome) {

	public static EspecieResponse de(Especie especie) {
		return new EspecieResponse(especie.getId(), especie.getNome());
	}
}
