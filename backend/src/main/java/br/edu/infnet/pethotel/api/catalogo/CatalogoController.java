package br.edu.infnet.pethotel.api.catalogo;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.infnet.pethotel.api.anuncio.FotoAnuncioResponse;
import br.edu.infnet.pethotel.aplicacao.AnuncioFotoService;
import br.edu.infnet.pethotel.aplicacao.AnuncioService;
import br.edu.infnet.pethotel.modelo.Anuncio;
import br.edu.infnet.pethotel.repositorio.FotoAnuncioConteudo;
import br.edu.infnet.pethotel.repositorio.FotoAnuncioResumo;

@RestController
@RequestMapping("/api/catalogo")
@PreAuthorize("hasRole('TUTOR')")
public class CatalogoController {

	private final AnuncioService anuncioService;
	private final AnuncioFotoService fotoService;

	public CatalogoController(AnuncioService anuncioService, AnuncioFotoService fotoService) {
		this.anuncioService = anuncioService;
		this.fotoService = fotoService;
	}

	@GetMapping("/anuncios")
	public List<CatalogoAnuncioResponse> listar() {
		List<Anuncio> anuncios = anuncioService.listarCatalogo();
		Map<Long, List<FotoAnuncioResponse>> fotos = fotosDoCatalogo(anuncios);
		return anuncios.stream()
				.map(anuncio -> CatalogoAnuncioResponse.de(
						anuncio,
						fotos.getOrDefault(anuncio.getId(), List.of())))
				.toList();
	}

	@GetMapping("/anuncios/{id}")
	public CatalogoAnuncioResponse buscarPorId(@PathVariable Long id) {
		Anuncio anuncio = anuncioService.buscarNoCatalogo(id);
		List<FotoAnuncioResponse> fotos = fotoService.listarResumos(List.of(id))
				.stream()
				.map(FotoAnuncioResponse::catalogo)
				.toList();
		return CatalogoAnuncioResponse.de(anuncio, fotos);
	}

	@GetMapping("/fotos/{idFoto}")
	public ResponseEntity<byte[]> buscarFoto(@PathVariable Long idFoto) {
		FotoAnuncioConteudo conteudo = fotoService.buscarConteudoDoCatalogo(idFoto);
		byte[] dados = conteudo.dados();
		ContentDisposition disposicao = ContentDisposition.inline()
				.filename(conteudo.nomeOriginal(), StandardCharsets.UTF_8)
				.build();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(conteudo.tipoConteudo()))
				.contentLength(dados.length)
				.cacheControl(CacheControl.noStore())
				.header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
				.body(dados);
	}

	private Map<Long, List<FotoAnuncioResponse>> fotosDoCatalogo(Collection<Anuncio> anuncios) {
		List<Long> ids = anuncios.stream().map(Anuncio::getId).toList();
		Map<Long, List<FotoAnuncioResponse>> fotos = new LinkedHashMap<>();
		for (FotoAnuncioResumo foto : fotoService.listarResumos(ids)) {
			fotos.computeIfAbsent(foto.idAnuncio(), id -> new java.util.ArrayList<>())
					.add(FotoAnuncioResponse.catalogo(foto));
		}
		return fotos;
	}
}
