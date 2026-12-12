package br.edu.infnet.pethotel.aplicacao;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.aplicacao.excecao.EmailJaCadastradoException;
import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.modelo.Usuario;
import br.edu.infnet.pethotel.repositorio.UsuarioRepository;

@Service
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;

	public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public Usuario cadastrarTutor(String nome, String email, String senha) {
		String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);

		if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
			throw new EmailJaCadastradoException(emailNormalizado);
		}

		Usuario usuario = new Usuario(
				nome.trim(),
				emailNormalizado,
				passwordEncoder.encode(senha),
				PerfilUsuario.TUTOR);

		return usuarioRepository.save(usuario);
	}

	@Transactional(readOnly = true)
	public List<Usuario> listarTodos() {
		return usuarioRepository.findAll(Sort.by(Sort.Direction.ASC, "nome", "id"));
	}

	@Transactional(readOnly = true)
	public Usuario buscarPorId(Long id) {
		return usuarioRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o usuário", id));
	}
}
