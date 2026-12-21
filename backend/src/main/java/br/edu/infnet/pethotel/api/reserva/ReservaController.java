package br.edu.infnet.pethotel.api.reserva;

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

import br.edu.infnet.pethotel.aplicacao.ReservaService;
import br.edu.infnet.pethotel.modelo.Reserva;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reservas")
@PreAuthorize("hasRole('TUTOR')")
public class ReservaController {

	private final ReservaService reservaService;

	public ReservaController(ReservaService reservaService) {
		this.reservaService = reservaService;
	}

	@GetMapping
	public List<ReservaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
		return reservaService.listarDoTutor(idTutor(jwt)).stream()
				.map(ReservaResponse::de)
				.toList();
	}

	@GetMapping("/{id}")
	public ReservaResponse buscarPorId(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return ReservaResponse.de(reservaService.buscarDoTutor(id, idTutor(jwt)));
	}

	@PostMapping
	public ResponseEntity<ReservaResponse> solicitar(
			@Valid @RequestBody SolicitarReservaRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		Reserva reserva = reservaService.solicitar(
				idTutor(jwt),
				request.idAnuncio(),
				request.dataEntrada(),
				request.dataSaida(),
				request.idsAnimais());
		URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(reserva.getId())
				.toUri();
		return ResponseEntity.created(localizacao).body(ReservaResponse.de(reserva));
	}

	@PutMapping("/{id}/cancelamento")
	public ReservaResponse cancelar(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return ReservaResponse.de(reservaService.cancelarDoTutor(id, idTutor(jwt)));
	}

	private Long idTutor(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
