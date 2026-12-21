package br.edu.infnet.pethotel.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_reservas")
public class Reserva {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_reserva")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_anuncio", nullable = false)
	private Anuncio anuncio;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_tutor", nullable = false)
	private Usuario tutor;

	@Column(name = "data_entrada", nullable = false)
	private LocalDate dataEntrada;

	@Column(name = "data_saida", nullable = false)
	private LocalDate dataSaida;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 25)
	private StatusReserva status = StatusReserva.PENDENTE;

	@Column(name = "check_in_em")
	private LocalDateTime checkInEm;

	@Column(name = "check_out_em")
	private LocalDateTime checkOutEm;

	@Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
	private BigDecimal valorTotal;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;

	@OneToMany(mappedBy = "reserva")
	private Set<ReservaAnimal> animais = new LinkedHashSet<>();

	protected Reserva() {
	}

	public Reserva(
			Anuncio anuncio,
			Usuario tutor,
			LocalDate dataEntrada,
			LocalDate dataSaida,
			BigDecimal valorTotal) {
		this.anuncio = anuncio;
		this.tutor = tutor;
		this.dataEntrada = dataEntrada;
		this.dataSaida = dataSaida;
		this.valorTotal = valorTotal;
	}

	public ReservaAnimal adicionarAnimal(Animal animal, BigDecimal valorDiaria) {
		ReservaAnimal reservaAnimal = new ReservaAnimal(this, animal, valorDiaria);
		animais.add(reservaAnimal);
		return reservaAnimal;
	}

	public void confirmar() {
		status = StatusReserva.CONFIRMADA;
	}

	public void cancelar() {
		status = StatusReserva.CANCELADA;
	}

	public void realizarCheckIn(LocalDateTime momento) {
		status = StatusReserva.EM_ANDAMENTO;
		checkInEm = momento;
	}

	public void realizarCheckOut(LocalDateTime momento) {
		status = StatusReserva.FINALIZADA;
		checkOutEm = momento;
	}

	@PrePersist
	private void preencherDatasDeCriacaoEAtualizacao() {
		LocalDateTime agora = LocalDateTime.now();
		criadoEm = agora;
		atualizadoEm = agora;
	}

	@PreUpdate
	private void preencherDataDeAtualizacao() {
		atualizadoEm = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public Anuncio getAnuncio() {
		return anuncio;
	}

	public Usuario getTutor() {
		return tutor;
	}

	public LocalDate getDataEntrada() {
		return dataEntrada;
	}

	public LocalDate getDataSaida() {
		return dataSaida;
	}

	public StatusReserva getStatus() {
		return status;
	}

	public LocalDateTime getCheckInEm() {
		return checkInEm;
	}

	public LocalDateTime getCheckOutEm() {
		return checkOutEm;
	}

	public BigDecimal getValorTotal() {
		return valorTotal;
	}

	public Set<ReservaAnimal> getAnimais() {
		return animais;
	}

	public LocalDateTime getCriadoEm() {
		return criadoEm;
	}

	public LocalDateTime getAtualizadoEm() {
		return atualizadoEm;
	}
}
