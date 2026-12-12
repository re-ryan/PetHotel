package br.edu.infnet.pethotel.api.autenticacao;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.infnet.pethotel.seguranca.UsuarioAutenticado;

@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {

	@GetMapping("/csrf")
	public CsrfResponse consultarTokenCsrf(CsrfToken csrfToken) {
		return new CsrfResponse(csrfToken.getToken(), csrfToken.getHeaderName());
	}

	@GetMapping("/sessao")
	public SessaoResponse consultarSessao(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return SessaoResponse.de(usuario);
	}
}
