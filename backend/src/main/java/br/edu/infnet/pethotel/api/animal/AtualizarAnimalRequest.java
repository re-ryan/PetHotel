package br.edu.infnet.pethotel.api.animal;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record AtualizarAnimalRequest(
		@NotNull(message = "A espécie é obrigatória.")
		Long idEspecie,

		@NotBlank(message = "O nome do animal é obrigatório.")
		@Size(max = 100, message = "O nome do animal deve ter no máximo 100 caracteres.")
		String nome,

		@Size(max = 100, message = "A raça deve ter no máximo 100 caracteres.")
		String raca,

		@PastOrPresent(message = "A data de nascimento não pode estar no futuro.")
		LocalDate dataNascimento,

		@DecimalMin(value = "0.01", message = "O peso deve ser maior que zero.")
		@Digits(integer = 3, fraction = 2, message = "O peso deve ter no máximo três inteiros e duas casas decimais.")
		BigDecimal pesoKg,

		@Size(max = 2000, message = "As restrições alimentares devem ter no máximo 2000 caracteres.")
		String restricoesAlimentares,

		@Size(max = 2000, message = "As necessidades especiais devem ter no máximo 2000 caracteres.")
		String necessidadesEspeciais,

		@Size(max = 2000, message = "Os medicamentos devem ter no máximo 2000 caracteres.")
		String medicamentos,

		@Size(max = 2000, message = "As instruções de cuidado devem ter no máximo 2000 caracteres.")
		String instrucoesCuidado,

		@Size(max = 2000, message = "As observações devem ter no máximo 2000 caracteres.")
		String observacoes) {
}
