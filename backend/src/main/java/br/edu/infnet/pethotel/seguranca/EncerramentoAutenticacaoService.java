package br.edu.infnet.pethotel.seguranca;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class EncerramentoAutenticacaoService {

	private final TokenRevogadoService tokenRevogadoService;
	private final CookieJwtService cookieJwtService;
	private final CsrfTokenRepository csrfTokenRepository;
	private final SecurityContextLogoutHandler securityContextLogoutHandler = new SecurityContextLogoutHandler();

	public EncerramentoAutenticacaoService(
			TokenRevogadoService tokenRevogadoService,
			CookieJwtService cookieJwtService,
			CsrfTokenRepository csrfTokenRepository) {
		this.tokenRevogadoService = tokenRevogadoService;
		this.cookieJwtService = cookieJwtService;
		this.csrfTokenRepository = csrfTokenRepository;
	}

	public void encerrar(
			Jwt jwt,
			Authentication authentication,
			HttpServletRequest request,
			HttpServletResponse response) {
		tokenRevogadoService.revogar(jwt);
		cookieJwtService.remover(response);
		csrfTokenRepository.saveToken(null, request, response);
		securityContextLogoutHandler.logout(request, response, authentication);
	}
}
