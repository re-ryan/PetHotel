package br.edu.infnet.pethotel.api.autenticacao;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.infnet.pethotel.aplicacao.UsuarioService;
import br.edu.infnet.pethotel.aplicacao.excecao.CredenciaisInvalidasException;
import br.edu.infnet.pethotel.seguranca.CookieJwtService;
import br.edu.infnet.pethotel.seguranca.DetalhesUsuario;
import br.edu.infnet.pethotel.seguranca.EncerramentoAutenticacaoService;
import br.edu.infnet.pethotel.seguranca.TokenJwtService;
import br.edu.infnet.pethotel.seguranca.TokenRevogadoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {

	private final AuthenticationManager authenticationManager;
	private final TokenJwtService tokenJwtService;
	private final CookieJwtService cookieJwtService;
	private final TokenRevogadoService tokenRevogadoService;
	private final EncerramentoAutenticacaoService encerramentoAutenticacaoService;
	private final UsuarioService usuarioService;
	private final CsrfTokenRepository csrfTokenRepository;

	public AutenticacaoController(
			AuthenticationManager authenticationManager,
			TokenJwtService tokenJwtService,
			CookieJwtService cookieJwtService,
			TokenRevogadoService tokenRevogadoService,
			EncerramentoAutenticacaoService encerramentoAutenticacaoService,
			UsuarioService usuarioService,
			CsrfTokenRepository csrfTokenRepository) {
		this.authenticationManager = authenticationManager;
		this.tokenJwtService = tokenJwtService;
		this.cookieJwtService = cookieJwtService;
		this.tokenRevogadoService = tokenRevogadoService;
		this.encerramentoAutenticacaoService = encerramentoAutenticacaoService;
		this.usuarioService = usuarioService;
		this.csrfTokenRepository = csrfTokenRepository;
	}

	@GetMapping("/csrf")
	public CsrfResponse consultarTokenCsrf(CsrfToken csrfToken) {
		return new CsrfResponse(csrfToken.getToken(), csrfToken.getHeaderName());
	}

	@PostMapping("/login")
	public UsuarioAutenticadoResponse autenticar(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse) {
		try {
			Authentication authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(
							request.email().trim(), request.senha()));
			DetalhesUsuario usuario = (DetalhesUsuario) authentication.getPrincipal();
			String token = tokenJwtService.emitir(usuario);

			tokenRevogadoService.removerExpirados();
			cookieJwtService.adicionar(servletResponse, token);
			renovarTokenCsrf(servletRequest, servletResponse);
			return UsuarioAutenticadoResponse.de(usuario);
		} catch (AuthenticationException exception) {
			throw new CredenciaisInvalidasException();
		}
	}

	@GetMapping("/usuario-atual")
	public UsuarioAutenticadoResponse consultarUsuarioAtual(@AuthenticationPrincipal Jwt jwt) {
		Long idUsuario = Long.valueOf(jwt.getSubject());
		return UsuarioAutenticadoResponse.de(usuarioService.buscarPorId(idUsuario));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(
			@AuthenticationPrincipal Jwt jwt,
			Authentication authentication,
			HttpServletRequest request,
			HttpServletResponse response) {
		encerramentoAutenticacaoService.encerrar(jwt, authentication, request, response);
		return ResponseEntity.noContent().build();
	}

	private void renovarTokenCsrf(HttpServletRequest request, HttpServletResponse response) {
		csrfTokenRepository.saveToken(null, request, response);
		CsrfToken novoToken = csrfTokenRepository.generateToken(request);
		csrfTokenRepository.saveToken(novoToken, request, response);
	}
}
