package br.edu.infnet.pethotel.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.modelo.Anfitriao;
import br.edu.infnet.pethotel.modelo.TipoAnfitriao;
import br.edu.infnet.pethotel.modelo.Usuario;
import br.edu.infnet.pethotel.repositorio.AnfitriaoRepository;

@Service
public class AnfitriaoService {

	private final AnfitriaoRepository anfitriaoRepository;
	private final UsuarioService usuarioService;

	public AnfitriaoService(
			AnfitriaoRepository anfitriaoRepository,
			UsuarioService usuarioService) {
		this.anfitriaoRepository = anfitriaoRepository;
		this.usuarioService = usuarioService;
	}

	@Transactional(readOnly = true)
	public List<Anfitriao> listarTodos() {
		return anfitriaoRepository.findAllByOrderByNomePublicoAscIdAsc();
	}

	@Transactional(readOnly = true)
	public Anfitriao buscarPorId(Long id) {
		return anfitriaoRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o anfitrião", id));
	}

	@Transactional
	public Anfitriao cadastrar(
			String nome,
			String email,
			String senha,
			String nomePublico,
			TipoAnfitriao tipo,
			String telefone,
			String descricao) {
		Usuario usuario = usuarioService.cadastrarAnfitriao(nome, email, senha);
		Anfitriao anfitriao = new Anfitriao(
				usuario,
				nomePublico.trim(),
				tipo,
				telefone.trim(),
				normalizarTextoOpcional(descricao));
		return anfitriaoRepository.save(anfitriao);
	}

	@Transactional
	public Anfitriao atualizar(
			Long id,
			String nome,
			String email,
			String nomePublico,
			TipoAnfitriao tipo,
			String telefone,
			String descricao) {
		Anfitriao anfitriao = buscarPorId(id);
		usuarioService.atualizarAnfitriao(anfitriao.getUsuario().getId(), nome, email);
		anfitriao.atualizarDados(
				nomePublico.trim(),
				tipo,
				telefone.trim(),
				normalizarTextoOpcional(descricao));
		return anfitriao;
	}

	@Transactional
	public Anfitriao alterarAtivacao(Long id, boolean ativo) {
		Anfitriao anfitriao = buscarPorId(id);
		usuarioService.alterarAtivacaoAnfitriao(anfitriao.getUsuario().getId(), ativo);
		anfitriao.alterarAtivacao(ativo);
		return anfitriao;
	}

	private String normalizarTextoOpcional(String texto) {
		return texto == null || texto.isBlank() ? null : texto.trim();
	}
}
