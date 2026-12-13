package br.edu.infnet.pethotel.api.autenticacao;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.modelo.Usuario;
import br.edu.infnet.pethotel.seguranca.DetalhesUsuario;

public record UsuarioAutenticadoResponse(
		Long id,
		String nome,
		String email,
		PerfilUsuario perfil) {

	public static UsuarioAutenticadoResponse de(DetalhesUsuario usuario) {
		return new UsuarioAutenticadoResponse(
				usuario.id(), usuario.nome(), usuario.email(), usuario.perfil());
	}

	public static UsuarioAutenticadoResponse de(Usuario usuario) {
		return new UsuarioAutenticadoResponse(
				usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil());
	}
}
