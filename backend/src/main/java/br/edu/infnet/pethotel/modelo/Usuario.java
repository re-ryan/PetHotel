package br.edu.infnet.pethotel.modelo;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_usuarios")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_usuario")
	private Long id;

	@Column(nullable = false, length = 100)
	private String nome;

	@Column(nullable = false, length = 150)
	private String email;

	@Column(name = "senha_hash", nullable = false)
	private String senhaHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PerfilUsuario perfil;

	@Column(nullable = false)
	private boolean ativo = true;

	@Column(name = "versao_autenticacao", nullable = false)
	private long versaoAutenticacao;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;

	protected Usuario() {
	}

	public Usuario(String nome, String email, String senhaHash, PerfilUsuario perfil) {
		this.nome = nome;
		this.email = email;
		this.senhaHash = senhaHash;
		this.perfil = perfil;
	}

	public void atualizarDados(String nome, String email) {
		this.nome = nome;
		this.email = email;
	}

	public void inativar() {
		alterarAtivacao(false);
	}

	public void alterarAtivacao(boolean ativo) {
		if (this.ativo != ativo) {
			this.ativo = ativo;
			versaoAutenticacao++;
		}
	}

	public void redefinirSenha(String novaSenhaHash) {
		senhaHash = novaSenhaHash;
		versaoAutenticacao++;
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

	public String getNome() {
		return nome;
	}

	public String getEmail() {
		return email;
	}

	public String getSenhaHash() {
		return senhaHash;
	}

	public PerfilUsuario getPerfil() {
		return perfil;
	}

	public boolean isAtivo() {
		return ativo;
	}

	public long getVersaoAutenticacao() {
		return versaoAutenticacao;
	}

	public LocalDateTime getCriadoEm() {
		return criadoEm;
	}

	public LocalDateTime getAtualizadoEm() {
		return atualizadoEm;
	}
}
