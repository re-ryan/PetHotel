package br.edu.infnet.pethotel.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_animais")
public class Animal {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_animal")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_tutor", nullable = false)
	private Usuario tutor;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_especie", nullable = false)
	private Especie especie;

	@Column(nullable = false, length = 100)
	private String nome;

	@Column(length = 100)
	private String raca;

	@Column(name = "data_nascimento")
	private LocalDate dataNascimento;

	@Column(name = "peso_kg", precision = 5, scale = 2)
	private BigDecimal pesoKg;

	@Column(name = "restricoes_alimentares")
	private String restricoesAlimentares;

	@Column(name = "necessidades_especiais")
	private String necessidadesEspeciais;

	private String medicamentos;

	@Column(name = "instrucoes_cuidado")
	private String instrucoesCuidado;

	private String observacoes;

	@Column(nullable = false)
	private boolean ativo = true;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;

	protected Animal() {
	}

	public Animal(
			Usuario tutor,
			Especie especie,
			String nome,
			String raca,
			LocalDate dataNascimento,
			BigDecimal pesoKg,
			String restricoesAlimentares,
			String necessidadesEspeciais,
			String medicamentos,
			String instrucoesCuidado,
			String observacoes) {
		this.tutor = tutor;
		atualizarDados(
				especie,
				nome,
				raca,
				dataNascimento,
				pesoKg,
				restricoesAlimentares,
				necessidadesEspeciais,
				medicamentos,
				instrucoesCuidado,
				observacoes);
	}

	public void atualizarDados(
			Especie especie,
			String nome,
			String raca,
			LocalDate dataNascimento,
			BigDecimal pesoKg,
			String restricoesAlimentares,
			String necessidadesEspeciais,
			String medicamentos,
			String instrucoesCuidado,
			String observacoes) {
		this.especie = especie;
		this.nome = nome;
		this.raca = raca;
		this.dataNascimento = dataNascimento;
		this.pesoKg = pesoKg;
		this.restricoesAlimentares = restricoesAlimentares;
		this.necessidadesEspeciais = necessidadesEspeciais;
		this.medicamentos = medicamentos;
		this.instrucoesCuidado = instrucoesCuidado;
		this.observacoes = observacoes;
	}

	public void alterarAtivacao(boolean ativo) {
		this.ativo = ativo;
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

	public Usuario getTutor() {
		return tutor;
	}

	public Especie getEspecie() {
		return especie;
	}

	public String getNome() {
		return nome;
	}

	public String getRaca() {
		return raca;
	}

	public LocalDate getDataNascimento() {
		return dataNascimento;
	}

	public BigDecimal getPesoKg() {
		return pesoKg;
	}

	public String getRestricoesAlimentares() {
		return restricoesAlimentares;
	}

	public String getNecessidadesEspeciais() {
		return necessidadesEspeciais;
	}

	public String getMedicamentos() {
		return medicamentos;
	}

	public String getInstrucoesCuidado() {
		return instrucoesCuidado;
	}

	public String getObservacoes() {
		return observacoes;
	}

	public boolean isAtivo() {
		return ativo;
	}

	public LocalDateTime getCriadoEm() {
		return criadoEm;
	}

	public LocalDateTime getAtualizadoEm() {
		return atualizadoEm;
	}
}
