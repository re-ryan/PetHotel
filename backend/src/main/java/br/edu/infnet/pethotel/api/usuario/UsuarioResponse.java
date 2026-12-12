package br.edu.infnet.pethotel.api.usuario;

import java.time.LocalDateTime;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.modelo.Usuario;

public record UsuarioResponse(
		Long id,
		String nome,
		String email,
		PerfilUsuario perfil,
		boolean ativo,
		LocalDateTime criadoEm) {

	public static UsuarioResponse de(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getPerfil(),
				usuario.isAtivo(),
				usuario.getCriadoEm());
	}
}
