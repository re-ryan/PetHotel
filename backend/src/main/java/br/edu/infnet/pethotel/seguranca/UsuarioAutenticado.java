package br.edu.infnet.pethotel.seguranca;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.modelo.Usuario;

public record UsuarioAutenticado(
		Long id,
		String nome,
		String email,
		String senhaHash,
		PerfilUsuario perfil) implements UserDetails {

	public static UsuarioAutenticado de(Usuario usuario) {
		return new UsuarioAutenticado(
				usuario.getId(),
				usuario.getNome(),
				usuario.getEmail(),
				usuario.getSenhaHash(),
				usuario.getPerfil());
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
	}

	@Override
	public String getPassword() {
		return senhaHash;
	}

	@Override
	public String getUsername() {
		return email;
	}
}
