package br.edu.infnet.pethotel.api.autenticacao;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.seguranca.UsuarioAutenticado;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AutenticacaoIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void deveManterStatusETokenCsrfPublicos() throws Exception {
		mockMvc.perform(get("/api/status"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Content-Type-Options", "nosniff"));

		mockMvc.perform(get("/api/autenticacao/csrf"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.nomeCabecalho").value("X-CSRF-TOKEN"));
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
				.content(usuarioValido("Ryan", "ryan@example.com")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.erro").value("Acesso negado"));
	}

	@Test
	void deveAutenticarTutorEManterSuaSessao() throws Exception {
		SessaoCsrf sessaoCsrf = iniciarSessaoCsrf();
		cadastrarTutor(sessaoCsrf, "Ryan", "ryan@example.com");

		mockMvc.perform(post("/api/autenticacao/login")
				.session(sessaoCsrf.session())
				.header(sessaoCsrf.nomeCabecalho(), sessaoCsrf.token())
				.param("username", "RYAN@EXAMPLE.COM")
				.param("password", "senha-segura"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Ryan"))
				.andExpect(jsonPath("$.email").value("ryan@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"))
				.andExpect(jsonPath("$.senha").doesNotExist())
				.andExpect(jsonPath("$.senhaHash").doesNotExist());

		mockMvc.perform(get("/api/autenticacao/sessao").session(sessaoCsrf.session()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("ryan@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"));
	}

	@Test
	void deveRejeitarCredenciaisInvalidasSemInformarQualCampoFalhou() throws Exception {
		SessaoCsrf sessaoCsrf = iniciarSessaoCsrf();

		mockMvc.perform(post("/api/autenticacao/login")
				.session(sessaoCsrf.session())
				.header(sessaoCsrf.nomeCabecalho(), sessaoCsrf.token())
				.param("username", "inexistente@example.com")
				.param("password", "senha-incorreta"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.erro").value("Não autenticado"))
				.andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
	}

	@Test
	void deveRejeitarLoginDeTutorInativoComAMesmaMensagemGenerica() throws Exception {
		SessaoCsrf sessaoCsrf = iniciarSessaoCsrf();
		Long idTutor = cadastrarTutor(sessaoCsrf, "Ryan", "ryan@example.com");
		jdbcTemplate.update("UPDATE tb_usuarios SET ativo = FALSE WHERE id_usuario = ?", idTutor);

		mockMvc.perform(post("/api/autenticacao/login")
				.session(sessaoCsrf.session())
				.header(sessaoCsrf.nomeCabecalho(), sessaoCsrf.token())
				.param("username", "ryan@example.com")
				.param("password", "senha-segura"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
	}

	@Test
	void deveImpedirTutorDeConsultarOutroUsuarioEAListaAdministrativa() throws Exception {
		SessaoCsrf sessaoCsrf = iniciarSessaoCsrf();
		Long idRyan = cadastrarTutor(sessaoCsrf, "Ryan", "ryan@example.com");
		Long idAna = cadastrarTutor(sessaoCsrf, "Ana", "ana@example.com");
		UsuarioAutenticado ryan = tutor(idRyan, "ryan@example.com");

		mockMvc.perform(get("/api/usuarios/{id}", idAna).with(user(ryan)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.erro").value("Acesso negado"));

		mockMvc.perform(get("/api/usuarios").with(user(ryan)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.erro").value("Acesso negado"));
	}

	@Test
	void deveEncerrarSessaoQuandoTutorDesativaAPropriaConta() throws Exception {
		SessaoCsrf sessaoCsrf = iniciarSessaoCsrf();
		Long idTutor = cadastrarTutor(sessaoCsrf, "Ryan", "ryan@example.com");

		mockMvc.perform(post("/api/autenticacao/login")
				.session(sessaoCsrf.session())
				.header(sessaoCsrf.nomeCabecalho(), sessaoCsrf.token())
				.param("username", "ryan@example.com")
				.param("password", "senha-segura"))
				.andExpect(status().isOk());

		SessaoCsrf csrfAutenticado = obterCsrf(sessaoCsrf.session());
		mockMvc.perform(delete("/api/usuarios/{id}", idTutor)
				.session(csrfAutenticado.session())
				.header(csrfAutenticado.nomeCabecalho(), csrfAutenticado.token()))
				.andExpect(status().isNoContent());

		assertTrue(sessaoCsrf.session().isInvalid());
	}

	private SessaoCsrf iniciarSessaoCsrf() throws Exception {
		return obterCsrf(null);
	}

	private SessaoCsrf obterCsrf(MockHttpSession session) throws Exception {
		var requisicao = get("/api/autenticacao/csrf");
		if (session != null) {
			requisicao.session(session);
		}
		MvcResult resultado = mockMvc.perform(requisicao)
				.andExpect(status().isOk())
				.andReturn();
		String corpo = resultado.getResponse().getContentAsString();
		return new SessaoCsrf(
				(MockHttpSession) resultado.getRequest().getSession(false),
				JsonPath.read(corpo, "$.token"),
				JsonPath.read(corpo, "$.nomeCabecalho"));
	}

	private Long cadastrarTutor(SessaoCsrf sessaoCsrf, String nome, String email) throws Exception {
		MvcResult resultado = mockMvc.perform(post("/api/usuarios")
				.session(sessaoCsrf.session())
				.header(sessaoCsrf.nomeCabecalho(), sessaoCsrf.token())
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido(nome, email)))
				.andExpect(status().isCreated())
				.andReturn();
		String localizacao = resultado.getResponse().getHeader("Location");
		return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
	}

	private UsuarioAutenticado tutor(Long id, String email) {
		return new UsuarioAutenticado(id, "Tutor", email, "senha-hash", PerfilUsuario.TUTOR);
	}

	private String usuarioValido(String nome, String email) {
		return """
				{
				  "nome": "%s",
				  "email": "%s",
				  "senha": "senha-segura"
				}
				""".formatted(nome, email);
	}

	private record SessaoCsrf(MockHttpSession session, String token, String nomeCabecalho) {
	}
}
