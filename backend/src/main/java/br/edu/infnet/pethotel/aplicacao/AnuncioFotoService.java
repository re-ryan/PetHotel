package br.edu.infnet.pethotel.aplicacao;

import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import br.edu.infnet.pethotel.aplicacao.ImagemAnuncioProcessor.ImagemProcessada;
import br.edu.infnet.pethotel.aplicacao.excecao.ImagemAnuncioInvalidaException;
import br.edu.infnet.pethotel.aplicacao.excecao.LimiteFotosAnuncioException;
import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.modelo.Anuncio;
import br.edu.infnet.pethotel.modelo.AnuncioFoto;
import br.edu.infnet.pethotel.repositorio.AnuncioFotoRepository;
import br.edu.infnet.pethotel.repositorio.AnuncioRepository;
import br.edu.infnet.pethotel.repositorio.FotoAnuncioConteudo;
import br.edu.infnet.pethotel.repositorio.FotoAnuncioResumo;

@Service
public class AnuncioFotoService {

	private static final int LIMITE_FOTOS = 5;
	private static final int LIMITE_DESCRICAO_ALTERNATIVA = 160;

	private final AnuncioFotoRepository fotoRepository;
	private final AnuncioRepository anuncioRepository;
	private final ImagemAnuncioProcessor imagemProcessor;

	public AnuncioFotoService(
			AnuncioFotoRepository fotoRepository,
			AnuncioRepository anuncioRepository,
			ImagemAnuncioProcessor imagemProcessor) {
		this.fotoRepository = fotoRepository;
		this.anuncioRepository = anuncioRepository;
		this.imagemProcessor = imagemProcessor;
	}

	@Transactional(readOnly = true)
	public List<FotoAnuncioResumo> listarResumos(Collection<Long> idsAnuncios) {
		if (idsAnuncios.isEmpty()) return List.of();
		return fotoRepository.listarResumos(idsAnuncios);
	}

	@Transactional
	public FotoAnuncioResumo cadastrar(
			Long idAnuncio,
			Long idUsuario,
			MultipartFile arquivo,
			String descricaoAlternativa) {
		Anuncio anuncio = buscarAnuncioDoAnfitriaoParaAtualizar(idAnuncio, idUsuario);
		if (fotoRepository.countByAnuncioId(idAnuncio) >= LIMITE_FOTOS) {
			throw new LimiteFotosAnuncioException();
		}

		ImagemProcessada imagem = imagemProcessor.processar(arquivo);
		int ordem = buscarPrimeiraOrdemDisponivel(idAnuncio);
		AnuncioFoto foto = new AnuncioFoto(
				anuncio,
				imagem.tipoConteudo(),
				imagem.nomeOriginal(),
				normalizarDescricao(descricaoAlternativa),
				ordem,
				imagem.dados());
		fotoRepository.saveAndFlush(foto);
		return new FotoAnuncioResumo(
				foto.getId(),
				idAnuncio,
				foto.getDescricaoAlternativa(),
				foto.getOrdem());
	}

	@Transactional(readOnly = true)
	public FotoAnuncioConteudo buscarConteudoDoAnfitriao(
			Long idAnuncio,
			Long idFoto,
			Long idUsuario) {
		return fotoRepository.buscarConteudoDoAnfitriao(idAnuncio, idFoto, idUsuario)
				.orElseThrow(() -> new RecursoNaoEncontradoException("a fotografia", idFoto));
	}

	@Transactional(readOnly = true)
	public FotoAnuncioConteudo buscarConteudoDoCatalogo(Long idFoto) {
		return fotoRepository.buscarConteudoDoCatalogo(idFoto)
				.orElseThrow(() -> new RecursoNaoEncontradoException("a fotografia", idFoto));
	}

	@Transactional
	public void excluir(Long idAnuncio, Long idFoto, Long idUsuario) {
		buscarAnuncioDoAnfitriaoParaAtualizar(idAnuncio, idUsuario);
		if (fotoRepository.excluirDoAnfitriao(idAnuncio, idFoto, idUsuario) == 0) {
			throw new RecursoNaoEncontradoException("a fotografia", idFoto);
		}
	}

	private Anuncio buscarAnuncioDoAnfitriaoParaAtualizar(Long idAnuncio, Long idUsuario) {
		return anuncioRepository.buscarDoAnfitriaoParaAtualizar(idAnuncio, idUsuario)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o anúncio", idAnuncio));
	}

	private String normalizarDescricao(String descricao) {
		if (descricao == null || descricao.isBlank()) return null;
		String normalizada = descricao.trim();
		if (normalizada.length() > LIMITE_DESCRICAO_ALTERNATIVA) {
			throw new ImagemAnuncioInvalidaException(
					"A descrição da fotografia deve ter no máximo 160 caracteres.");
		}
		return normalizada;
	}

	private int buscarPrimeiraOrdemDisponivel(Long idAnuncio) {
		List<Integer> ordensOcupadas = fotoRepository.listarOrdens(idAnuncio);
		for (int ordem = 1; ordem <= LIMITE_FOTOS; ordem++) {
			if (!ordensOcupadas.contains(ordem)) return ordem;
		}
		throw new LimiteFotosAnuncioException();
	}
}
