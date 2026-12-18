package br.edu.infnet.pethotel.api.anuncio;

import jakarta.validation.constraints.NotNull;

public record AlterarDisponibilidadeAnuncioRequest(
		@NotNull(message = "Informe se o anúncio deve aceitar novas solicitações.")
		Boolean disponivel) {
}
