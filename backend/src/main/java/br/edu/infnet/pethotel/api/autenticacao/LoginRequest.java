package br.edu.infnet.pethotel.api.autenticacao;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
		@NotBlank(message = "Informe o e-mail.")
		@Email(message = "Informe um e-mail válido.")
		@Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
		String email,

		@NotBlank(message = "Informe a senha.")
		@Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
		String senha) {
}
