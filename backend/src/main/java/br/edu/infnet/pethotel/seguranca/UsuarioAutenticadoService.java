package br.edu.infnet.pethotel.seguranca;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.repositorio.UsuarioRepository;

@Service
public class UsuarioAutenticadoService implements UserDetailsService {

	private final UsuarioRepository usuarioRepository;

	public UsuarioAutenticadoService(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		return usuarioRepository.findByEmailIgnoreCaseAndAtivoTrue(email.trim())
				.map(UsuarioAutenticado::de)
				.orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));
	}
}
