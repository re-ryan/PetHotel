package br.edu.infnet.pethotel.api.anfitriao;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.edu.infnet.pethotel.aplicacao.AnfitriaoService;
import br.edu.infnet.pethotel.modelo.Anfitriao;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/anfitrioes")
@PreAuthorize("hasRole('ADMIN')")
public class AnfitriaoController {

	private final AnfitriaoService anfitriaoService;

	public AnfitriaoController(AnfitriaoService anfitriaoService) {
		this.anfitriaoService = anfitriaoService;
	}

	@GetMapping
	public List<AnfitriaoResponse> listar() {
		return anfitriaoService.listarTodos()
				.stream()
				.map(AnfitriaoResponse::de)
				.toList();
	}

	@GetMapping("/{id}")
	public AnfitriaoResponse buscarPorId(@PathVariable Long id) {
		return AnfitriaoResponse.de(anfitriaoService.buscarPorId(id));
	}

	@PostMapping
	public ResponseEntity<AnfitriaoResponse> cadastrar(
			@Valid @RequestBody CriarAnfitriaoRequest request) {
		Anfitriao anfitriao = anfitriaoService.cadastrar(
				request.nome(),
				request.email(),
				request.senha(),
				request.nomePublico(),
				request.tipo(),
				request.telefone(),
				request.descricao());
		URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(anfitriao.getId())
				.toUri();

		return ResponseEntity.created(localizacao).body(AnfitriaoResponse.de(anfitriao));
	}

	@PutMapping("/{id}")
	public AnfitriaoResponse atualizar(
			@PathVariable Long id,
			@Valid @RequestBody AtualizarAnfitriaoRequest request) {
		return AnfitriaoResponse.de(anfitriaoService.atualizar(
				id,
				request.nome(),
				request.email(),
				request.nomePublico(),
				request.tipo(),
				request.telefone(),
				request.descricao()));
	}

	@PutMapping("/{id}/ativacao")
	public AnfitriaoResponse alterarAtivacao(
			@PathVariable Long id,
			@Valid @RequestBody AlterarAtivacaoAnfitriaoRequest request) {
		return AnfitriaoResponse.de(anfitriaoService.alterarAtivacao(id, request.ativo()));
	}
}
