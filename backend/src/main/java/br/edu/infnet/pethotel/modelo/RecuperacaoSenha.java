package br.edu.infnet.pethotel.modelo;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_recuperacoes_senha")
public class RecuperacaoSenha {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_recuperacao_senha")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_usuario", nullable = false)
	private Usuario usuario;

	@Column(name = "token_hash", nullable = false, length = 64)
	private String tokenHash;

	@Column(name = "expira_em", nullable = false)
	private Instant expiraEm;

	@Column(name = "usado_em")
	private Instant usadoEm;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private Instant criadoEm;

	protected RecuperacaoSenha() {
	}

	public RecuperacaoSenha(
			Usuario usuario,
			String tokenHash,
			Instant criadoEm,
			Instant expiraEm) {
		this.usuario = usuario;
		this.tokenHash = tokenHash;
		this.criadoEm = criadoEm;
		this.expiraEm = expiraEm;
	}

	public boolean podeSerUsadaEm(Instant momento) {
		return usadoEm == null && expiraEm.isAfter(momento) && usuario.isAtivo();
	}

	public void marcarComoUsada(Instant momento) {
		if (usadoEm == null) {
			usadoEm = momento;
		}
	}

	public Long getId() {
		return id;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public Instant getExpiraEm() {
		return expiraEm;
	}

	public Instant getUsadoEm() {
		return usadoEm;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}
}
