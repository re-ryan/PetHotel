package br.edu.infnet.pethotel.api.anfitriao;

import jakarta.validation.constraints.NotNull;

public record AlterarAtivacaoAnfitriaoRequest(
		@NotNull(message = "Informe se o anfitrião deve permanecer ativo.")
		Boolean ativo) {
}
