package br.edu.infnet.pethotel.api.reserva;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

import br.edu.infnet.pethotel.modelo.Reserva;
import br.edu.infnet.pethotel.modelo.StatusReserva;

public record ReservaRecebidaResponse(
		Long id,
		Long idAnuncio,
		String nomeAnuncio,
		String nomeTutor,
		LocalDate dataEntrada,
		LocalDate dataSaida,
		long quantidadeDiarias,
		StatusReserva status,
		LocalDateTime checkInEm,
		LocalDateTime checkOutEm,
		BigDecimal valorTotal,
		List<ReservaAnimalResponse> animais,
		LocalDateTime criadoEm) {

	public static ReservaRecebidaResponse de(Reserva reserva) {
		List<ReservaAnimalResponse> animais = reserva.getAnimais().stream()
				.sorted(Comparator.comparing(
						item -> item.getAnimal().getNome(),
						String.CASE_INSENSITIVE_ORDER))
				.map(ReservaAnimalResponse::de)
				.toList();
		return new ReservaRecebidaResponse(
				reserva.getId(),
				reserva.getAnuncio().getId(),
				reserva.getAnuncio().getNome(),
				reserva.getTutor().getNome(),
				reserva.getDataEntrada(),
				reserva.getDataSaida(),
				ChronoUnit.DAYS.between(reserva.getDataEntrada(), reserva.getDataSaida()),
				reserva.getStatus(),
				reserva.getCheckInEm(),
				reserva.getCheckOutEm(),
				reserva.getValorTotal(),
				animais,
				reserva.getCriadoEm());
	}
}
