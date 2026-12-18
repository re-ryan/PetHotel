package br.edu.infnet.pethotel.api.anuncio;

import java.math.BigDecimal;
import java.util.Set;

import br.edu.infnet.pethotel.modelo.TipoServico;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AtualizarAnuncioRequest(
		@NotBlank(message = "O nome do anúncio é obrigatório.")
		@Size(max = 120, message = "O nome do anúncio deve ter no máximo 120 caracteres.")
		String nome,

		@NotBlank(message = "A descrição do anúncio é obrigatória.")
		@Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres.")
		String descricao,

		@NotNull(message = "O tipo de serviço é obrigatório.")
		TipoServico tipoServico,

		@NotBlank(message = "A cidade é obrigatória.")
		@Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres.")
		String cidade,

		@NotBlank(message = "O estado é obrigatório.")
		@Pattern(regexp = "[A-Za-z]{2}", message = "O estado deve conter a sigla com duas letras.")
		String estado,

		@Positive(message = "A capacidade máxima deve ser maior que zero.")
		int capacidadeMaxima,

		@NotNull(message = "O valor da diária é obrigatório.")
		@DecimalMin(value = "0.01", message = "O valor da diária deve ser maior que zero.")
		@Digits(integer = 8, fraction = 2, message = "O valor da diária deve ter no máximo oito inteiros e duas casas decimais.")
		BigDecimal valorDiaria,

		@NotEmpty(message = "Selecione ao menos uma espécie aceita.")
		Set<@NotNull(message = "A espécie informada é inválida.") Long> idEspecies) {
}
