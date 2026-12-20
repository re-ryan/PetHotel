package br.edu.infnet.pethotel.api.reserva;

import java.math.BigDecimal;

import br.edu.infnet.pethotel.modelo.ReservaAnimal;

public record ReservaAnimalResponse(
		Long idAnimal,
		String nome,
		String especie,
		BigDecimal valorDiaria) {

	public static ReservaAnimalResponse de(ReservaAnimal reservaAnimal) {
		return new ReservaAnimalResponse(
				reservaAnimal.getAnimal().getId(),
				reservaAnimal.getAnimal().getNome(),
				reservaAnimal.getAnimal().getEspecie().getNome(),
				reservaAnimal.getValorDiaria());
	}
}
