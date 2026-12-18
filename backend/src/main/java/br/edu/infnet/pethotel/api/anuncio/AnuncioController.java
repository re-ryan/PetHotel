package br.edu.infnet.pethotel.api.anuncio;

import java.net.URI;
import java.util.List;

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
import br.edu.infnet.pethotel.modelo.Anuncio;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/anuncios")
@PreAuthorize("hasRole('ANFITRIAO')")
public class AnuncioController {

	private final AnuncioService anuncioService;

	public AnuncioController(AnuncioService anuncioService) {
		this.anuncioService = anuncioService;
	}

	@GetMapping
	public List<AnuncioResponse> listar(@AuthenticationPrincipal Jwt jwt) {
		return anuncioService.listarDoAnfitriao(idUsuario(jwt))
				.stream()
				.map(AnuncioResponse::de)
				.toList();
	}

	@GetMapping("/{id}")
	public AnuncioResponse buscarPorId(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return AnuncioResponse.de(anuncioService.buscarDoAnfitriao(id, idUsuario(jwt)));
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
		return AnuncioResponse.de(anuncioService.atualizar(
				id,
				idUsuario(jwt),
				request.nome(),
				request.descricao(),
				request.tipoServico(),
				request.cidade(),
				request.estado(),
				request.capacidadeMaxima(),
				request.valorDiaria(),
				request.idEspecies()));
	}

	@PutMapping("/{id}/disponibilidade")
	public AnuncioResponse alterarDisponibilidade(
			@PathVariable Long id,
			@Valid @RequestBody AlterarDisponibilidadeAnuncioRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return AnuncioResponse.de(anuncioService.alterarDisponibilidade(
				id,
				idUsuario(jwt),
				request.disponivel()));
	}

	@PutMapping("/{id}/ativacao")
	public AnuncioResponse alterarAtivacao(
			@PathVariable Long id,
			@Valid @RequestBody AlterarAtivacaoAnuncioRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return AnuncioResponse.de(anuncioService.alterarAtivacao(
				id,
				idUsuario(jwt),
				request.ativo()));
	}

	private Long idUsuario(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
