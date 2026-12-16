package br.edu.infnet.pethotel.aplicacao;

import java.util.List;
import java.util.Locale;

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
		return cadastrar(nome, email, senha, PerfilUsuario.TUTOR);
	}

	@Transactional
	public Usuario cadastrarAnfitriao(String nome, String email, String senha) {
		return cadastrar(nome, email, senha, PerfilUsuario.ANFITRIAO);
	}

	private Usuario cadastrar(String nome, String email, String senha, PerfilUsuario perfil) {
		String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);

		if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
			throw new EmailJaCadastradoException(emailNormalizado);
		}

		Usuario usuario = new Usuario(
				nome.trim(),
				emailNormalizado,
				passwordEncoder.encode(senha),
				perfil);

		return usuarioRepository.save(usuario);
	}

	@Transactional
	public void garantirAdministradorInicial(String nome, String email, String senha) {
		String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
		Usuario usuarioExistente = usuarioRepository.findByEmailIgnoreCase(emailNormalizado).orElse(null);
		if (usuarioExistente != null) {
			if (usuarioExistente.getPerfil() != PerfilUsuario.ADMIN || !usuarioExistente.isAtivo()) {
				throw new IllegalStateException(
						"O e-mail configurado para a administração já pertence a outra conta ou está inativo.");
			}
			return;
		}

		Usuario administrador = new Usuario(
				nome.trim(),
				emailNormalizado,
				passwordEncoder.encode(senha),
				PerfilUsuario.ADMIN);
		usuarioRepository.save(administrador);
	}

	@Transactional(readOnly = true)
	public List<Usuario> listarTodos() {
		return usuarioRepository.findByAtivoTrueOrderByNomeAscIdAsc();
	}

	@Transactional(readOnly = true)
	public Usuario buscarPorId(Long id) {
		return usuarioRepository.findByIdAndAtivoTrue(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o usuário", id));
	}

	@Transactional
	public Usuario atualizarTutor(Long id, String nome, String email) {
		Usuario tutor = buscarTutorAtivo(id);
		String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);

		if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(emailNormalizado, id)) {
			throw new EmailJaCadastradoException(emailNormalizado);
		}

		tutor.atualizarDados(nome.trim(), emailNormalizado);
		return tutor;
	}

	@Transactional
	public void inativarTutor(Long id) {
		Usuario tutor = usuarioRepository.findById(id)
				.filter(usuario -> usuario.getPerfil() == PerfilUsuario.TUTOR)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o tutor", id));

		if (tutor.isAtivo()) {
			tutor.inativar();
		}
	}

	@Transactional
	public Usuario atualizarAnfitriao(Long id, String nome, String email) {
		Usuario anfitriao = buscarPorPerfil(id, PerfilUsuario.ANFITRIAO, "o usuário anfitrião");
		String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);

		if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(emailNormalizado, id)) {
			throw new EmailJaCadastradoException(emailNormalizado);
		}

		anfitriao.atualizarDados(nome.trim(), emailNormalizado);
		return anfitriao;
	}

	@Transactional
	public Usuario alterarAtivacaoAnfitriao(Long id, boolean ativo) {
		Usuario anfitriao = buscarPorPerfil(id, PerfilUsuario.ANFITRIAO, "o usuário anfitrião");
		anfitriao.alterarAtivacao(ativo);
		return anfitriao;
	}

	private Usuario buscarTutorAtivo(Long id) {
		return usuarioRepository.findByIdAndAtivoTrue(id)
				.filter(usuario -> usuario.getPerfil() == PerfilUsuario.TUTOR)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o tutor", id));
	}

	private Usuario buscarPorPerfil(Long id, PerfilUsuario perfil, String descricao) {
		return usuarioRepository.findById(id)
				.filter(usuario -> usuario.getPerfil() == perfil)
				.orElseThrow(() -> new RecursoNaoEncontradoException(descricao, id));
	}
}
