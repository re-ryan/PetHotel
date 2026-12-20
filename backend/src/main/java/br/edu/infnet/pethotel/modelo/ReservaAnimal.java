package br.edu.infnet.pethotel.modelo;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_reserva_animais")
public class ReservaAnimal {

	@EmbeddedId
	private ReservaAnimalChave chave;

	@MapsId("idReserva")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_reserva", nullable = false)
	private Reserva reserva;

	@MapsId("idAnimal")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_animal", nullable = false)
	private Animal animal;

	@Column(name = "valor_diaria", nullable = false, precision = 10, scale = 2)
	private BigDecimal valorDiaria;

	protected ReservaAnimal() {
	}

	public ReservaAnimal(Reserva reserva, Animal animal, BigDecimal valorDiaria) {
		this.chave = new ReservaAnimalChave(reserva.getId(), animal.getId());
		this.reserva = reserva;
		this.animal = animal;
		this.valorDiaria = valorDiaria;
	}

	public ReservaAnimalChave getChave() {
		return chave;
	}

	public Reserva getReserva() {
		return reserva;
	}

	public Animal getAnimal() {
		return animal;
	}

	public BigDecimal getValorDiaria() {
		return valorDiaria;
	}
}
