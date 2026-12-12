package br.edu.infnet.pethotel.api.usuario;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.edu.infnet.pethotel.aplicacao.UsuarioService;
import br.edu.infnet.pethotel.modelo.Usuario;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

	private final UsuarioService usuarioService;

	public UsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public List<UsuarioResponse> listar() {
		return usuarioService.listarTodos()
				.stream()
				.map(UsuarioResponse::de)
				.toList();
	}

	@GetMapping("/{id}")
	public UsuarioResponse buscarPorId(@PathVariable Long id) {
		return UsuarioResponse.de(usuarioService.buscarPorId(id));
	}

	@PostMapping
	public ResponseEntity<UsuarioResponse> cadastrar(@Valid @RequestBody CriarUsuarioRequest request) {
		Usuario usuario = usuarioService.cadastrarTutor(
				request.nome(),
				request.email(),
				request.senha());
		URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(usuario.getId())
				.toUri();

		return ResponseEntity.created(localizacao).body(UsuarioResponse.de(usuario));
	}
}
