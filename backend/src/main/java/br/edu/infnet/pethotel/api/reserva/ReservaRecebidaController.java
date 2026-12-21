package br.edu.infnet.pethotel.api.reserva;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.infnet.pethotel.aplicacao.ReservaService;

@RestController
@RequestMapping("/api/reservas-recebidas")
@PreAuthorize("hasRole('ANFITRIAO')")
public class ReservaRecebidaController {

	private final ReservaService reservaService;

	public ReservaRecebidaController(ReservaService reservaService) {
		this.reservaService = reservaService;
	}

	@GetMapping
	public List<ReservaRecebidaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
		return reservaService.listarDoAnfitriao(idUsuario(jwt)).stream()
				.map(ReservaRecebidaResponse::de)
				.toList();
	}

	@GetMapping("/{id}")
	public ReservaRecebidaResponse buscarPorId(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return ReservaRecebidaResponse.de(
				reservaService.buscarDoAnfitriao(id, idUsuario(jwt)));
	}

	@PutMapping("/{id}/confirmacao")
	public ReservaRecebidaResponse confirmar(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return ReservaRecebidaResponse.de(
				reservaService.confirmarDoAnfitriao(id, idUsuario(jwt)));
	}

	@PutMapping("/{id}/cancelamento")
	public ReservaRecebidaResponse cancelar(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return ReservaRecebidaResponse.de(
				reservaService.cancelarDoAnfitriao(id, idUsuario(jwt)));
	}

	@PutMapping("/{id}/check-in")
	public ReservaRecebidaResponse realizarCheckIn(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return ReservaRecebidaResponse.de(
				reservaService.realizarCheckInDoAnfitriao(id, idUsuario(jwt)));
	}

	@PutMapping("/{id}/check-out")
	public ReservaRecebidaResponse realizarCheckOut(
			@PathVariable Long id,
			@AuthenticationPrincipal Jwt jwt) {
		return ReservaRecebidaResponse.de(
				reservaService.realizarCheckOutDoAnfitriao(id, idUsuario(jwt)));
	}

	private Long idUsuario(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
