package br.edu.infnet.pethotel.api.anfitriao;

import br.edu.infnet.pethotel.modelo.TipoAnfitriao;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CriarAnfitriaoRequest(
		@NotBlank(message = "O nome do responsável é obrigatório.")
		@Size(max = 100, message = "O nome do responsável deve ter no máximo 100 caracteres.")
		String nome,

		@NotBlank(message = "O e-mail é obrigatório.")
		@Email(message = "Informe um e-mail válido.")
		@Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
		String email,

		@NotBlank(message = "A senha inicial é obrigatória.")
		@Size(min = 8, max = 72, message = "A senha inicial deve ter entre 8 e 72 caracteres.")
		String senha,

		@NotBlank(message = "O nome público é obrigatório.")
		@Size(max = 100, message = "O nome público deve ter no máximo 100 caracteres.")
		String nomePublico,

		@NotNull(message = "O tipo do anfitrião é obrigatório.")
		TipoAnfitriao tipo,

		@NotBlank(message = "O telefone é obrigatório.")
		@Size(min = 8, max = 20, message = "O telefone deve ter entre 8 e 20 caracteres.")
		String telefone,

		@Size(max = 1000, message = "A descrição deve ter no máximo 1000 caracteres.")
		String descricao) {
}
