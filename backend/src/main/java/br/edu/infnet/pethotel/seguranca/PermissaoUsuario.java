package br.edu.infnet.pethotel.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;

@Component("permissaoUsuario")
public class PermissaoUsuario {

	public boolean podeConsultar(Long idUsuario, Authentication authentication) {
		UsuarioAutenticado usuario = obterUsuario(authentication);
		return usuario != null
				&& (usuario.perfil() == PerfilUsuario.ADMIN || usuario.id().equals(idUsuario));
	}

	public boolean podeAlterar(Long idUsuario, Authentication authentication) {
		UsuarioAutenticado usuario = obterUsuario(authentication);
		return usuario != null
				&& usuario.perfil() == PerfilUsuario.TUTOR
				&& usuario.id().equals(idUsuario);
	}

	private UsuarioAutenticado obterUsuario(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UsuarioAutenticado usuario)) {
			return null;
		}
		return usuario;
	}
}
