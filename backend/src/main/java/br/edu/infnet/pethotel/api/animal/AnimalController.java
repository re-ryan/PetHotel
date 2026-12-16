package br.edu.infnet.pethotel.api.animal;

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

import br.edu.infnet.pethotel.aplicacao.AnimalService;
import br.edu.infnet.pethotel.modelo.Animal;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/animais")
@PreAuthorize("hasRole('TUTOR')")
public class AnimalController {

	private final AnimalService animalService;

	public AnimalController(AnimalService animalService) {
		this.animalService = animalService;
	}

	@GetMapping
	public List<AnimalResponse> listar(@AuthenticationPrincipal Jwt jwt) {
		return animalService.listarDoTutor(idTutor(jwt))
				.stream()
				.map(AnimalResponse::de)
				.toList();
	}

	@GetMapping("/{id}")
	public AnimalResponse buscarPorId(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return AnimalResponse.de(animalService.buscarDoTutor(id, idTutor(jwt)));
	}

	@PostMapping
	public ResponseEntity<AnimalResponse> cadastrar(
			@Valid @RequestBody CriarAnimalRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Animal animal = animalService.cadastrar(
				idTutor(jwt),
				request.idEspecie(),
				request.nome(),
				request.raca(),
				request.dataNascimento(),
				request.pesoKg(),
				request.restricoesAlimentares(),
				request.necessidadesEspeciais(),
				request.medicamentos(),
				request.instrucoesCuidado(),
				request.observacoes());
		URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(animal.getId())
				.toUri();

		return ResponseEntity.created(localizacao).body(AnimalResponse.de(animal));
	}

	@PutMapping("/{id}")
	public AnimalResponse atualizar(
			@PathVariable Long id,
			@Valid @RequestBody AtualizarAnimalRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return AnimalResponse.de(animalService.atualizar(
				id,
				idTutor(jwt),
				request.idEspecie(),
				request.nome(),
				request.raca(),
				request.dataNascimento(),
				request.pesoKg(),
				request.restricoesAlimentares(),
				request.necessidadesEspeciais(),
				request.medicamentos(),
				request.instrucoesCuidado(),
				request.observacoes()));
	}

	@PutMapping("/{id}/ativacao")
	public AnimalResponse alterarAtivacao(
			@PathVariable Long id,
			@Valid @RequestBody AlterarAtivacaoAnimalRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return AnimalResponse.de(
				animalService.alterarAtivacao(id, idTutor(jwt), request.ativo()));
	}

	private Long idTutor(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
