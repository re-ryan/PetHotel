package br.edu.infnet.pethotel.modelo;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_tokens_revogados")
public class TokenRevogado {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_token_revogado")
	private Long id;

	@Column(name = "id_usuario", nullable = false)
	private Long idUsuario;

	@Column(name = "identificador_token", nullable = false, unique = true, length = 36)
	private String identificadorToken;

	@Column(name = "revogado_em", nullable = false, updatable = false)
	private Instant revogadoEm;

	@Column(name = "expira_em", nullable = false, updatable = false)
	private Instant expiraEm;

	protected TokenRevogado() {
	}

	public TokenRevogado(Long idUsuario, String identificadorToken, Instant revogadoEm, Instant expiraEm) {
		this.idUsuario = idUsuario;
		this.identificadorToken = identificadorToken;
		this.revogadoEm = revogadoEm;
		this.expiraEm = expiraEm;
	}

	public Long getId() {
		return id;
	}

	public Long getIdUsuario() {
		return idUsuario;
	}

	public String getIdentificadorToken() {
		return identificadorToken;
	}

	public Instant getRevogadoEm() {
		return revogadoEm;
	}

	public Instant getExpiraEm() {
		return expiraEm;
	}
}
