package br.edu.infnet.pethotel.api.anuncio;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.edu.infnet.pethotel.aplicacao.AnuncioService;
import br.edu.infnet.pethotel.aplicacao.AnuncioFotoService;
import br.edu.infnet.pethotel.modelo.Anuncio;
import br.edu.infnet.pethotel.repositorio.FotoAnuncioResumo;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/anuncios")
@PreAuthorize("hasRole('ANFITRIAO')")
public class AnuncioController {

	private final AnuncioService anuncioService;
	private final AnuncioFotoService fotoService;

	public AnuncioController(AnuncioService anuncioService, AnuncioFotoService fotoService) {
		this.anuncioService = anuncioService;
		this.fotoService = fotoService;
	}

	@GetMapping
	public List<AnuncioResponse> listar(@AuthenticationPrincipal Jwt jwt) {
		List<Anuncio> anuncios = anuncioService.listarDoAnfitriao(idUsuario(jwt));
		Map<Long, List<FotoAnuncioResponse>> fotos = fotosDoGerenciamento(anuncios);
		return anuncios.stream()
				.map(anuncio -> AnuncioResponse.de(
						anuncio,
						fotos.getOrDefault(anuncio.getId(), List.of())))
				.toList();
	}

	@GetMapping("/{id}")
	public AnuncioResponse buscarPorId(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		Anuncio anuncio = anuncioService.buscarDoAnfitriao(id, idUsuario(jwt));
		return AnuncioResponse.de(anuncio, listarFotos(anuncio.getId()));
	}

	@PostMapping
	public ResponseEntity<AnuncioResponse> cadastrar(
			@Valid @RequestBody CriarAnuncioRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Anuncio anuncio = anuncioService.cadastrar(
				idUsuario(jwt),
				request.nome(),
				request.descricao(),
				request.tipoServico(),
				request.cidade(),
				request.estado(),
				request.capacidadeMaxima(),
				request.valorDiaria(),
				request.idEspecies());
		URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(anuncio.getId())
				.toUri();
		return ResponseEntity.created(localizacao).body(AnuncioResponse.de(anuncio));
	}

	@PutMapping("/{id}")
	public AnuncioResponse atualizar(
			@PathVariable Long id,
			@Valid @RequestBody AtualizarAnuncioRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Anuncio anuncio = anuncioService.atualizar(
				id,
				idUsuario(jwt),
				request.nome(),
				request.descricao(),
				request.tipoServico(),
				request.cidade(),
				request.estado(),
				request.capacidadeMaxima(),
				request.valorDiaria(),
				request.idEspecies());
		return AnuncioResponse.de(anuncio, listarFotos(id));
	}

	@PutMapping("/{id}/disponibilidade")
	public AnuncioResponse alterarDisponibilidade(
			@PathVariable Long id,
			@Valid @RequestBody AlterarDisponibilidadeAnuncioRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Anuncio anuncio = anuncioService.alterarDisponibilidade(
				id,
				idUsuario(jwt),
				request.disponivel());
		return AnuncioResponse.de(anuncio, listarFotos(id));
	}

	@PutMapping("/{id}/ativacao")
	public AnuncioResponse alterarAtivacao(
			@PathVariable Long id,
			@Valid @RequestBody AlterarAtivacaoAnuncioRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Anuncio anuncio = anuncioService.alterarAtivacao(
				id,
				idUsuario(jwt),
				request.ativo());
		return AnuncioResponse.de(anuncio, listarFotos(id));
	}

	private List<FotoAnuncioResponse> listarFotos(Long idAnuncio) {
		return fotoService.listarResumos(List.of(idAnuncio))
				.stream()
				.map(FotoAnuncioResponse::gerenciamento)
				.toList();
	}

	private Map<Long, List<FotoAnuncioResponse>> fotosDoGerenciamento(Collection<Anuncio> anuncios) {
		List<Long> ids = anuncios.stream().map(Anuncio::getId).toList();
		Map<Long, List<FotoAnuncioResponse>> fotos = new LinkedHashMap<>();
		for (FotoAnuncioResumo foto : fotoService.listarResumos(ids)) {
			fotos.computeIfAbsent(foto.idAnuncio(), id -> new ArrayList<>())
					.add(FotoAnuncioResponse.gerenciamento(foto));
		}
		return fotos;
	}

	private Long idUsuario(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
