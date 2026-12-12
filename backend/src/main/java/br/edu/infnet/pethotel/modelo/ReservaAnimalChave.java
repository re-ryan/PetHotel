package br.edu.infnet.pethotel.modelo;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class ReservaAnimalChave implements Serializable {

	@Column(name = "id_reserva")
	private Long idReserva;

	@Column(name = "id_animal")
	private Long idAnimal;

	protected ReservaAnimalChave() {
	}

	public ReservaAnimalChave(Long idReserva, Long idAnimal) {
		this.idReserva = idReserva;
		this.idAnimal = idAnimal;
	}

	public Long getIdReserva() {
		return idReserva;
	}

	public Long getIdAnimal() {
		return idAnimal;
	}

	@Override
	public boolean equals(Object objeto) {
		if (this == objeto) {
			return true;
		}
		if (!(objeto instanceof ReservaAnimalChave outraChave)) {
			return false;
		}
		return Objects.equals(idReserva, outraChave.idReserva)
				&& Objects.equals(idAnimal, outraChave.idAnimal);
	}

	@Override
	public int hashCode() {
		return Objects.hash(idReserva, idAnimal);
	}
}
