package br.edu.infnet.pethotel.api.anfitriao;

import java.time.LocalDateTime;

import br.edu.infnet.pethotel.modelo.Anfitriao;
import br.edu.infnet.pethotel.modelo.TipoAnfitriao;

public record AnfitriaoResponse(
		Long id,
		Long idUsuario,
		String nome,
		String email,
		String nomePublico,
		TipoAnfitriao tipo,
		String telefone,
		String descricao,
		boolean ativo,
		LocalDateTime criadoEm,
		LocalDateTime atualizadoEm) {

	public static AnfitriaoResponse de(Anfitriao anfitriao) {
		return new AnfitriaoResponse(
				anfitriao.getId(),
				anfitriao.getUsuario().getId(),
				anfitriao.getUsuario().getNome(),
				anfitriao.getUsuario().getEmail(),
				anfitriao.getNomePublico(),
				anfitriao.getTipo(),
				anfitriao.getTelefone(),
				anfitriao.getDescricao(),
				anfitriao.isAtivo() && anfitriao.getUsuario().isAtivo(),
				anfitriao.getCriadoEm(),
				anfitriao.getAtualizadoEm());
	}
}
