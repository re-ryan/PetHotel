package br.edu.infnet.pethotel.api.reserva;

import java.time.LocalDate;
import java.util.Set;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SolicitarReservaRequest(
		@NotNull(message = "O anúncio é obrigatório.")
		@Positive(message = "O anúncio deve possuir um identificador válido.")
		Long idAnuncio,

		@NotNull(message = "A data de entrada é obrigatória.")
		@FutureOrPresent(message = "A data de entrada não pode estar no passado.")
		LocalDate dataEntrada,

		@NotNull(message = "A data de saída é obrigatória.")
		@Future(message = "A data de saída deve estar no futuro.")
		LocalDate dataSaida,

		@NotEmpty(message = "Selecione ao menos um animal.")
		Set<@NotNull @Positive Long> idsAnimais) {
}
