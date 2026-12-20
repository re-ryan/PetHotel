package br.edu.infnet.pethotel.modelo;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_anuncio_fotos")
public class AnuncioFoto {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_foto")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_anuncio", nullable = false)
	private Anuncio anuncio;

	@Column(name = "tipo_conteudo", nullable = false, length = 30)
	private String tipoConteudo;

	@Column(name = "nome_original", nullable = false, length = 255)
	private String nomeOriginal;

	@Column(name = "descricao_alternativa", length = 160)
	private String descricaoAlternativa;

	@Column(nullable = false)
	private int ordem;

	@Column(name = "tamanho_bytes", nullable = false)
	private int tamanhoBytes;

	@Column(nullable = false, columnDefinition = "BYTEA")
	private byte[] dados;

	@Column(name = "criado_em", nullable = false, updatable = false)
	private LocalDateTime criadoEm;

	protected AnuncioFoto() {
	}

	public AnuncioFoto(
			Anuncio anuncio,
			String tipoConteudo,
			String nomeOriginal,
			String descricaoAlternativa,
			int ordem,
			byte[] dados) {
		this.anuncio = anuncio;
		this.tipoConteudo = tipoConteudo;
		this.nomeOriginal = nomeOriginal;
		this.descricaoAlternativa = descricaoAlternativa;
		this.ordem = ordem;
		this.dados = dados.clone();
		this.tamanhoBytes = dados.length;
	}

	@PrePersist
	private void preencherDataDeCriacao() {
		criadoEm = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public Anuncio getAnuncio() {
		return anuncio;
	}

	public String getTipoConteudo() {
		return tipoConteudo;
	}

	public String getNomeOriginal() {
		return nomeOriginal;
	}

	public String getDescricaoAlternativa() {
		return descricaoAlternativa;
	}

	public int getOrdem() {
		return ordem;
	}

	public int getTamanhoBytes() {
		return tamanhoBytes;
	}

	public byte[] getDados() {
		return dados.clone();
	}

	public LocalDateTime getCriadoEm() {
		return criadoEm;
	}
}
