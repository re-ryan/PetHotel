package br.edu.infnet.pethotel.api.autenticacao;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.seguranca.UsuarioAutenticado;

public record SessaoResponse(
		Long id,
		String nome,
		String email,
		PerfilUsuario perfil) {

	public static SessaoResponse de(UsuarioAutenticado usuario) {
		return new SessaoResponse(usuario.id(), usuario.nome(), usuario.email(), usuario.perfil());
	}
}
