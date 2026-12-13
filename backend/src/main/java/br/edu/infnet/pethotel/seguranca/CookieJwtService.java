package br.edu.infnet.pethotel.seguranca;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class CookieJwtService {

	private final JwtProperties jwtProperties;

	public CookieJwtService(JwtProperties jwtProperties) {
		this.jwtProperties = jwtProperties;
	}

	public void adicionar(HttpServletResponse response, String token) {
		Cookie cookie = criarCookie(token, Math.toIntExact(jwtProperties.duracao().toSeconds()));
		response.addCookie(cookie);
	}

	public void remover(HttpServletResponse response) {
		response.addCookie(criarCookie("", 0));
	}

	private Cookie criarCookie(String valor, int duracaoSegundos) {
		Cookie cookie = new Cookie(jwtProperties.nomeCookie(), valor);
		cookie.setHttpOnly(true);
		cookie.setSecure(jwtProperties.cookieSeguro());
		cookie.setPath("/");
		cookie.setMaxAge(duracaoSegundos);
		cookie.setAttribute("SameSite", "Lax");
		return cookie;
	}
}
