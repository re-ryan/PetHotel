package br.edu.infnet.pethotel.seguranca;

import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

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
}
