package br.edu.infnet.pethotel.api.anuncio;

import java.net.URI;
import java.nio.charset.StandardCharsets;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.edu.infnet.pethotel.aplicacao.AnuncioFotoService;
import br.edu.infnet.pethotel.repositorio.FotoAnuncioConteudo;
import br.edu.infnet.pethotel.repositorio.FotoAnuncioResumo;

@RestController
@RequestMapping("/api/anuncios/{idAnuncio}/fotos")
@PreAuthorize("hasRole('ANFITRIAO')")
public class AnuncioFotoController {

	private final AnuncioFotoService fotoService;

	public AnuncioFotoController(AnuncioFotoService fotoService) {
		this.fotoService = fotoService;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<FotoAnuncioResponse> cadastrar(
			@PathVariable Long idAnuncio,
			@RequestParam("arquivo") MultipartFile arquivo,
			@RequestParam(name = "descricaoAlternativa", required = false) String descricaoAlternativa,
			@AuthenticationPrincipal Jwt jwt) {
		FotoAnuncioResumo foto = fotoService.cadastrar(
				idAnuncio,
				idUsuario(jwt),
				arquivo,
				descricaoAlternativa);
		URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{idFoto}/conteudo")
				.buildAndExpand(foto.id())
				.toUri();
		return ResponseEntity.created(localizacao)
				.body(FotoAnuncioResponse.gerenciamento(foto));
	}

	@GetMapping("/{idFoto}/conteudo")
	public ResponseEntity<byte[]> buscarConteudo(
			@PathVariable Long idAnuncio,
			@PathVariable Long idFoto,
			@AuthenticationPrincipal Jwt jwt) {
		return responderConteudo(fotoService.buscarConteudoDoAnfitriao(
				idAnuncio,
				idFoto,
				idUsuario(jwt)));
	}

	@DeleteMapping("/{idFoto}")
	public ResponseEntity<Void> excluir(
			@PathVariable Long idAnuncio,
			@PathVariable Long idFoto,
			@AuthenticationPrincipal Jwt jwt) {
		fotoService.excluir(idAnuncio, idFoto, idUsuario(jwt));
		return ResponseEntity.noContent().build();
	}

	private ResponseEntity<byte[]> responderConteudo(FotoAnuncioConteudo conteudo) {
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

	private Long idUsuario(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
