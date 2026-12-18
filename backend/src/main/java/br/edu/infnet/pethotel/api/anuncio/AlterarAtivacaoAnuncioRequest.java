package br.edu.infnet.pethotel.api.anuncio;

import jakarta.validation.constraints.NotNull;

public record AlterarAtivacaoAnuncioRequest(
		@NotNull(message = "Informe se o anúncio deve permanecer ativo.")
		Boolean ativo) {
}
