package br.edu.infnet.pethotel.seguranca;

import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Aceita o token pelo cabeçalho Authorization ou pelo cookie HttpOnly. Nas rotas
 * públicas, um cookie antigo é ignorado para que um JWT expirado não impeça o
 * usuário de entrar, cadastrar-se ou recuperar a senha.
 */
@Component
public class CookieBearerTokenResolver implements BearerTokenResolver {

	private final DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();
	private final JwtProperties jwtProperties;

	public CookieBearerTokenResolver(JwtProperties jwtProperties) {
		this.jwtProperties = jwtProperties;
	}

	@Override
	public String resolve(HttpServletRequest request) {
		String tokenCabecalho = headerResolver.resolve(request);
		if (tokenCabecalho != null) {
			return tokenCabecalho;
		}
		if (deveIgnorarCookieEmRotaPublica(request)) {
			return null;
		}

		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}

		for (Cookie cookie : cookies) {
			if (jwtProperties.nomeCookie().equals(cookie.getName()) && !cookie.getValue().isBlank()) {
				return cookie.getValue();
			}
		}

		return null;
	}

	private boolean deveIgnorarCookieEmRotaPublica(HttpServletRequest request) {
		String metodo = request.getMethod();
		String caminho = request.getRequestURI();
		if ("GET".equals(metodo)) {
			return "/api/status".equals(caminho) || "/api/autenticacao/csrf".equals(caminho);
		}
		if (!"POST".equals(metodo)) {
			return false;
		}
		return "/api/autenticacao/login".equals(caminho)
				|| "/api/usuarios".equals(caminho)
				|| "/api/autenticacao/recuperacao-senha/solicitacoes".equals(caminho)
				|| "/api/autenticacao/recuperacao-senha/redefinicoes".equals(caminho);
	}
}
