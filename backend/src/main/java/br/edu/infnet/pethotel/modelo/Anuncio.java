package br.edu.infnet.pethotel.modelo;

import java.math.BigDecimal;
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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_anuncios")
public class Anuncio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_anuncio")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_anfitriao", nullable = false)
	private Anfitriao anfitriao;

	@Column(nullable = false, length = 120)
	private String nome;

	@Column(nullable = false)
	private String descricao;

	@Enumerated(EnumType.STRING)
	@Column(name = "tipo_servico", nullable = false, length = 30)
	private TipoServico tipoServico;

	@Column(nullable = false, length = 100)
	private String cidade;

	@Column(nullable = false, length = 2)
	private String estado;

	@Column(name = "capacidade_maxima", nullable = false)
	private int capacidadeMaxima;

	@Column(name = "valor_diaria", nullable = false, precision = 10, scale = 2)
	private BigDecimal valorDiaria;

	@Column(nullable = false)
	private boolean disponivel = true;

	@Column(nullable = false)
	private boolean ativo = true;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;

	@ManyToMany
	@JoinTable(
			name = "tb_anuncio_especies",
			joinColumns = @JoinColumn(name = "id_anuncio"),
			inverseJoinColumns = @JoinColumn(name = "id_especie"))
	private Set<Especie> especiesAceitas = new LinkedHashSet<>();

	protected Anuncio() {
	}

	public Anuncio(
			Anfitriao anfitriao,
			String nome,
			String descricao,
			TipoServico tipoServico,
			String cidade,
			String estado,
			int capacidadeMaxima,
			BigDecimal valorDiaria,
			Set<Especie> especiesAceitas) {
		this.anfitriao = anfitriao;
		atualizarDados(
				nome,
				descricao,
				tipoServico,
				cidade,
				estado,
				capacidadeMaxima,
				valorDiaria,
				especiesAceitas);
	}

	public void atualizarDados(
			String nome,
			String descricao,
			TipoServico tipoServico,
			String cidade,
			String estado,
			int capacidadeMaxima,
			BigDecimal valorDiaria,
			Set<Especie> especiesAceitas) {
		this.nome = nome;
		this.descricao = descricao;
		this.tipoServico = tipoServico;
		this.cidade = cidade;
		this.estado = estado;
		this.capacidadeMaxima = capacidadeMaxima;
		this.valorDiaria = valorDiaria;
		this.especiesAceitas.clear();
		this.especiesAceitas.addAll(especiesAceitas);
	}

	public void alterarDisponibilidade(boolean disponivel) {
		this.disponivel = disponivel;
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

	public Anfitriao getAnfitriao() {
		return anfitriao;
	}

	public String getNome() {
		return nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public TipoServico getTipoServico() {
		return tipoServico;
	}

	public String getCidade() {
		return cidade;
	}

	public String getEstado() {
		return estado;
	}

	public int getCapacidadeMaxima() {
		return capacidadeMaxima;
	}

	public BigDecimal getValorDiaria() {
		return valorDiaria;
	}

	public boolean isDisponivel() {
		return disponivel;
	}

	public boolean isAtivo() {
		return ativo;
	}

	public Set<Especie> getEspeciesAceitas() {
		return especiesAceitas;
	}

	public LocalDateTime getCriadoEm() {
		return criadoEm;
	}

	public LocalDateTime getAtualizadoEm() {
		return atualizadoEm;
	}
}
