package br.edu.infnet.pethotel.api.especie;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.infnet.pethotel.aplicacao.EspecieService;

@RestController
@RequestMapping("/api/especies")
public class EspecieController {

	private final EspecieService especieService;

	public EspecieController(EspecieService especieService) {
		this.especieService = especieService;
	}

	@GetMapping
	public List<EspecieResponse> listar() {
		return especieService.listarAtivas()
				.stream()
				.map(EspecieResponse::de)
				.toList();
	}

	@GetMapping("/{id}")
	public EspecieResponse buscarPorId(@PathVariable Long id) {
		return EspecieResponse.de(especieService.buscarAtivaPorId(id));
	}
}
