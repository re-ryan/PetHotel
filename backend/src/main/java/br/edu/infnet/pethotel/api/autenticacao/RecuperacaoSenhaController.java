package br.edu.infnet.pethotel.api.autenticacao;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.infnet.pethotel.aplicacao.RecuperacaoSenhaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/autenticacao/recuperacao-senha")
public class RecuperacaoSenhaController {

	private final RecuperacaoSenhaService recuperacaoSenhaService;

	public RecuperacaoSenhaController(RecuperacaoSenhaService recuperacaoSenhaService) {
		this.recuperacaoSenhaService = recuperacaoSenhaService;
	}

	@PostMapping("/solicitacoes")
	public ResponseEntity<Void> solicitar(
			@Valid @RequestBody SolicitarRecuperacaoSenhaRequest request) {
		recuperacaoSenhaService.solicitar(request.email());
		return ResponseEntity.accepted().build();
	}

	@PostMapping("/redefinicoes")
	public ResponseEntity<Void> redefinir(@Valid @RequestBody RedefinirSenhaRequest request) {
		recuperacaoSenhaService.redefinir(request.token(), request.novaSenha());
		return ResponseEntity.noContent().build();
	}
}
