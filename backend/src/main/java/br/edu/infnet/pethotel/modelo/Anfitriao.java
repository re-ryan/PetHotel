package br.edu.infnet.pethotel.modelo;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_anfitrioes")
public class Anfitriao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_anfitriao")
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_usuario", nullable = false)
	private Usuario usuario;

	@Column(name = "nome_publico", nullable = false, length = 100)
	private String nomePublico;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private TipoAnfitriao tipo;

	@Column(length = 20)
	private String telefone;

	private String descricao;

	@Column(nullable = false)
	private boolean ativo = true;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;

	protected Anfitriao() {
	}

	public Anfitriao(
			Usuario usuario,
			String nomePublico,
			TipoAnfitriao tipo,
			String telefone,
			String descricao) {
		this.usuario = usuario;
		this.nomePublico = nomePublico;
		this.tipo = tipo;
		this.telefone = telefone;
		this.descricao = descricao;
	}

	public void atualizarDados(
			String nomePublico,
			TipoAnfitriao tipo,
			String telefone,
			String descricao) {
		this.nomePublico = nomePublico;
		this.tipo = tipo;
		this.telefone = telefone;
		this.descricao = descricao;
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

	public Usuario getUsuario() {
		return usuario;
	}

	public String getNomePublico() {
		return nomePublico;
	}

	public TipoAnfitriao getTipo() {
		return tipo;
	}

	public String getTelefone() {
		return telefone;
	}

	public String getDescricao() {
		return descricao;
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
