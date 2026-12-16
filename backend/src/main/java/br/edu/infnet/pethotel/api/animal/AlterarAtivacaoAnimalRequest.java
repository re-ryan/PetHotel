package br.edu.infnet.pethotel.api.animal;

import jakarta.validation.constraints.NotNull;

public record AlterarAtivacaoAnimalRequest(
		@NotNull(message = "Informe se o animal deve permanecer ativo.")
		Boolean ativo) {
}
