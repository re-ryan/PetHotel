package br.edu.infnet.pethotel.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;

public record UsuarioAutenticado(Long id, PerfilUsuario perfil) {

	public static UsuarioAutenticado de(Authentication authentication) {
		if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
			return null;
		}

		try {
			return new UsuarioAutenticado(
					Long.valueOf(jwt.getSubject()),
					PerfilUsuario.valueOf(jwt.getClaimAsString("perfil")));
		} catch (IllegalArgumentException | NullPointerException exception) {
			return null;
		}
	}
}
