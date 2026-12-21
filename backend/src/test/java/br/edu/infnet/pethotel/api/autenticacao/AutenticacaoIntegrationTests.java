package br.edu.infnet.pethotel.api.autenticacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.ApoioAutenticacao;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AutenticacaoIntegrationTests {

	private static final String COOKIE_JWT = "PETHOTEL_TOKEN";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private JwtEncoder jwtEncoder;

	private ApoioAutenticacao apoio;

	@BeforeEach
	void prepararApoio() {
		apoio = new ApoioAutenticacao(mockMvc);
	}

	@Test
	void deveManterStatusETokenCsrfPublicosSemCriarSessao() throws Exception {
		mockMvc.perform(get("/api/status"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(cookie().doesNotExist("JSESSIONID"));

		mockMvc.perform(get("/api/autenticacao/csrf"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.nomeCabecalho").value("X-XSRF-TOKEN"))
				.andExpect(cookie().exists("XSRF-TOKEN"))
				.andExpect(cookie().doesNotExist("JSESSIONID"));
	}

	@Test
	void deveExigirAutenticacaoParaDadosProtegidos() throws Exception {
		mockMvc.perform(get("/api/especies"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.erro").value("Não autenticado"));

		mockMvc.perform(get("/api/usuarios"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensagem").value("Faça login para acessar este recurso."));
	}

	@Test
	void deveExigirCsrfMesmoNoCadastroPublico() throws Exception {
		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(apoio.usuarioValido("Ryan", "ryan@example.com")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.erro").value("Acesso negado"));
	}

	@Test
	void deveAutenticarTutorComJwtEmCookieHttpOnly() throws Exception {
		Long idTutor = apoio.cadastrarTutor("Ryan", "ryan@example.com");

		MvcResult login = mockMvc.perform(apoio.comCsrf(post("/api/autenticacao/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(apoio.loginValido("RYAN@EXAMPLE.COM"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(idTutor))
				.andExpect(jsonPath("$.nome").value("Ryan"))
				.andExpect(jsonPath("$.email").value("ryan@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"))
				.andExpect(jsonPath("$.senha").doesNotExist())
				.andExpect(jsonPath("$.senhaHash").doesNotExist())
				.andExpect(cookie().httpOnly(COOKIE_JWT, true))
				.andExpect(cookie().doesNotExist("JSESSIONID"))
				.andReturn();

		Cookie jwt = login.getResponse().getCookie(COOKIE_JWT);
		assertNotNull(jwt);
		assertEquals("Lax", jwt.getAttribute("SameSite"));

		mockMvc.perform(get("/api/autenticacao/usuario-atual").cookie(jwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("ryan@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"));
	}

	@Test
	void deveRejeitarCredenciaisInvalidasSemInformarQualCampoFalhou() throws Exception {
		mockMvc.perform(apoio.comCsrf(post("/api/autenticacao/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(apoio.loginValido("inexistente@example.com"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.erro").value("Não autenticado"))
				.andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."))
				.andExpect(cookie().doesNotExist(COOKIE_JWT));
	}

	@Test
	void deveRejeitarLoginDeTutorInativoComAMesmaMensagemGenerica() throws Exception {
		Long idTutor = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		jdbcTemplate.update("UPDATE tb_usuarios SET ativo = FALSE WHERE id_usuario = ?", idTutor);

		mockMvc.perform(apoio.comCsrf(post("/api/autenticacao/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(apoio.loginValido("ryan@example.com"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
	}

	@Test
	void deveImpedirTutorDeConsultarOutroUsuarioEAListaAdministrativa() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Long idAna = apoio.cadastrarTutor("Ana", "ana@example.com");
		Cookie jwtRyan = apoio.autenticar("ryan@example.com");

		mockMvc.perform(get("/api/usuarios/{id}", idAna).cookie(jwtRyan))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.erro").value("Acesso negado"));

		mockMvc.perform(get("/api/usuarios").cookie(jwtRyan))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.erro").value("Acesso negado"));
	}

	@Test
	void deveRevogarJwtEApagarCookieNoLogout() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie jwt = apoio.autenticar("ryan@example.com");

		mockMvc.perform(get("/api/especies").cookie(jwt))
				.andExpect(status().isOk());

		MvcResult logout = mockMvc.perform(apoio.comCsrf(post("/api/autenticacao/logout")
				.cookie(jwt)))
				.andExpect(status().isNoContent())
				.andReturn();

		Cookie cookieRemovido = logout.getResponse().getCookie(COOKIE_JWT);
		assertNotNull(cookieRemovido);
		assertEquals(0, cookieRemovido.getMaxAge());
		assertTrue(cookieRemovido.getValue().isEmpty());
		Long quantidadeRevogada = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_tokens_revogados",
				Long.class);
		assertEquals(1L, quantidadeRevogada);

		mockMvc.perform(get("/api/especies").cookie(jwt))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void deveRejeitarJwtAdulterado() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie jwt = apoio.autenticar("ryan@example.com");
		String tokenAdulterado = jwt.getValue().substring(0, jwt.getValue().length() - 1) + "x";

		mockMvc.perform(get("/api/especies").cookie(new Cookie(COOKIE_JWT, tokenAdulterado)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void deveIgnorarCookieInvalidoSomenteNasRotasEstritamentePublicas() throws Exception {
		Cookie cookieInvalido = new Cookie(COOKIE_JWT, "token-invalido");

		mockMvc.perform(get("/api/status").cookie(cookieInvalido))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/autenticacao/csrf").cookie(cookieInvalido))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/especies").cookie(cookieInvalido))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void deveAceitarJwtValidoNoCabecalhoAuthorization() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie jwt = apoio.autenticar("ryan@example.com");

		mockMvc.perform(get("/api/especies")
				.header("Authorization", "Bearer " + jwt.getValue()))
				.andExpect(status().isOk());
	}

	@Test
	void deveRejeitarJwtExpirado() throws Exception {
		Long idTutor = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Instant expiradoEm = Instant.now().minusSeconds(60);
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("pethotel")
				.subject(idTutor.toString())
				.issuedAt(expiradoEm.minusSeconds(900))
				.notBefore(expiradoEm.minusSeconds(900))
				.expiresAt(expiradoEm)
				.id(UUID.randomUUID().toString())
				.claim("perfil", "TUTOR")
				.build();
		String tokenExpirado = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

		mockMvc.perform(get("/api/especies")
				.cookie(new Cookie(COOKIE_JWT, tokenExpirado)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void naoDevePersistirTokenJwtForaDoCookie() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		MvcResult login = mockMvc.perform(apoio.comCsrf(post("/api/autenticacao/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(apoio.loginValido("ryan@example.com"))))
				.andExpect(status().isOk())
				.andReturn();

		String corpo = login.getResponse().getContentAsString();
		assertFalse(corpo.contains("eyJ"));
		assertNull(login.getResponse().getCookie("JSESSIONID"));
	}
}
