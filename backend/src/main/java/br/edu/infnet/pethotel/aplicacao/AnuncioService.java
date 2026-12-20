package br.edu.infnet.pethotel.aplicacao;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.modelo.Anfitriao;
import br.edu.infnet.pethotel.modelo.Anuncio;
import br.edu.infnet.pethotel.modelo.Especie;
import br.edu.infnet.pethotel.modelo.TipoServico;
import br.edu.infnet.pethotel.repositorio.AnfitriaoRepository;
import br.edu.infnet.pethotel.repositorio.AnuncioRepository;
import br.edu.infnet.pethotel.repositorio.EspecieRepository;

@Service
public class AnuncioService {

	private final AnuncioRepository anuncioRepository;
	private final AnfitriaoRepository anfitriaoRepository;
	private final EspecieRepository especieRepository;

	public AnuncioService(
			AnuncioRepository anuncioRepository,
			AnfitriaoRepository anfitriaoRepository,
			EspecieRepository especieRepository) {
		this.anuncioRepository = anuncioRepository;
		this.anfitriaoRepository = anfitriaoRepository;
		this.especieRepository = especieRepository;
	}

	@Transactional(readOnly = true)
	public List<Anuncio> listarDoAnfitriao(Long idUsuario) {
		return anuncioRepository.findAllByAnfitriaoUsuarioIdOrderByAtivoDescNomeAscIdAsc(idUsuario);
	}

	@Transactional(readOnly = true)
	public Anuncio buscarDoAnfitriao(Long id, Long idUsuario) {
		return anuncioRepository.findByIdAndAnfitriaoUsuarioId(id, idUsuario)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o anúncio", id));
	}

	@Transactional(readOnly = true)
	public List<Anuncio> listarCatalogo() {
		return anuncioRepository.listarCatalogoAtivo();
	}

	@Transactional(readOnly = true)
	public Anuncio buscarNoCatalogo(Long id) {
		return anuncioRepository.buscarNoCatalogo(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o anúncio", id));
	}

	@Transactional
	public Anuncio cadastrar(
			Long idUsuario,
			String nome,
			String descricao,
			TipoServico tipoServico,
			String cidade,
			String estado,
			int capacidadeMaxima,
			BigDecimal valorDiaria,
			Set<Long> idsEspecies) {
		Anfitriao anfitriao = buscarAnfitriaoAtivo(idUsuario);
		Set<Especie> especies = buscarEspeciesAtivas(idsEspecies);
		Anuncio anuncio = new Anuncio(
				anfitriao,
				nome.trim(),
				descricao.trim(),
				tipoServico,
				cidade.trim(),
				estado.trim().toUpperCase(Locale.ROOT),
				capacidadeMaxima,
				valorDiaria,
				especies);
		return anuncioRepository.save(anuncio);
	}

	@Transactional
	public Anuncio atualizar(
			Long id,
			Long idUsuario,
			String nome,
			String descricao,
			TipoServico tipoServico,
			String cidade,
			String estado,
			int capacidadeMaxima,
			BigDecimal valorDiaria,
			Set<Long> idsEspecies) {
		Anuncio anuncio = buscarDoAnfitriao(id, idUsuario);
		Set<Especie> especies = buscarEspeciesAtivas(idsEspecies);
		anuncio.atualizarDados(
				nome.trim(),
				descricao.trim(),
				tipoServico,
				cidade.trim(),
				estado.trim().toUpperCase(Locale.ROOT),
				capacidadeMaxima,
				valorDiaria,
				especies);
		return anuncio;
	}

	@Transactional
	public Anuncio alterarDisponibilidade(Long id, Long idUsuario, boolean disponivel) {
		Anuncio anuncio = buscarDoAnfitriao(id, idUsuario);
		anuncio.alterarDisponibilidade(disponivel);
		return anuncio;
	}

	@Transactional
	public Anuncio alterarAtivacao(Long id, Long idUsuario, boolean ativo) {
		Anuncio anuncio = buscarDoAnfitriao(id, idUsuario);
		anuncio.alterarAtivacao(ativo);
		return anuncio;
	}

	private Anfitriao buscarAnfitriaoAtivo(Long idUsuario) {
		return anfitriaoRepository.findByUsuarioIdAndAtivoTrue(idUsuario)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o anfitrião do usuário", idUsuario));
	}

	private Set<Especie> buscarEspeciesAtivas(Set<Long> idsEspecies) {
		List<Especie> especies = especieRepository
				.findAllByIdInAndAtivoTrueOrderByNomeAsc(idsEspecies);
		Set<Long> idsEncontrados = especies.stream()
				.map(Especie::getId)
				.collect(java.util.stream.Collectors.toSet());
		Long idAusente = idsEspecies.stream()
				.filter(id -> !idsEncontrados.contains(id))
				.findFirst()
				.orElse(null);
		if (idAusente != null) {
			throw new RecursoNaoEncontradoException("a espécie", idAusente);
		}
		return new LinkedHashSet<>(especies);
	}
}
