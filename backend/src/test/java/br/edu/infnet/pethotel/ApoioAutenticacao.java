package br.edu.infnet.pethotel;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import jakarta.servlet.http.Cookie;

public final class ApoioAutenticacao {

	private static final String SENHA = "senha-segura";
	private static final String COOKIE_JWT = "PETHOTEL_TOKEN";

	private final MockMvc mockMvc;

	public ApoioAutenticacao(MockMvc mockMvc) {
		this.mockMvc = mockMvc;
	}

	public Long cadastrarTutor(String nome, String email) throws Exception {
		MvcResult cadastro = mockMvc.perform(comCsrf(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido(nome, email))))
				.andExpect(status().isCreated())
				.andReturn();

		String localizacao = cadastro.getResponse().getHeader("Location");
		assertNotNull(localizacao);
		return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
	}

	public Cookie autenticar(String email) throws Exception {
		MvcResult login = mockMvc.perform(comCsrf(post("/api/autenticacao/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(loginValido(email))))
				.andExpect(status().isOk())
				.andReturn();

		Cookie cookie = login.getResponse().getCookie(COOKIE_JWT);
		assertNotNull(cookie);
		return cookie;
	}

	public <B extends AbstractMockHttpServletRequestBuilder<B>> B comCsrf(B request) throws Exception {
		MvcResult resultado = mockMvc.perform(get("/api/autenticacao/csrf"))
				.andExpect(status().isOk())
				.andReturn();
		String corpo = resultado.getResponse().getContentAsString();
		Cookie cookie = resultado.getResponse().getCookie("XSRF-TOKEN");
		assertNotNull(cookie);
		String nomeCabecalho = JsonPath.read(corpo, "$.nomeCabecalho");
		return request.cookie(cookie).header(nomeCabecalho, cookie.getValue());
	}

	public String loginValido(String email) {
		return """
				{
				  "email": "%s",
				  "senha": "%s"
				}
				""".formatted(email, SENHA);
	}

	public String usuarioValido(String nome, String email) {
		return """
				{
				  "nome": "%s",
				  "email": "%s",
				  "senha": "%s",
				  "perfil": "ANFITRIAO"
				}
				""".formatted(nome, email, SENHA);
	}
}
