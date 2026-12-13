package br.edu.infnet.pethotel.api.usuario;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.ApoioAutenticacao;
import br.edu.infnet.pethotel.aplicacao.UsuarioService;
import jakarta.servlet.http.Cookie;
import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UsuarioControllerIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private EntityManager entityManager;

	private ApoioAutenticacao apoio;

	@BeforeEach
	void prepararApoio() {
		apoio = new ApoioAutenticacao(mockMvc);
	}

	@Test
	void deveCadastrarTutorComSenhaProtegida() throws Exception {
		mockMvc.perform(apoio.comCsrf(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(apoio.usuarioValido("Ryan", "RYAN@EXAMPLE.COM"))))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/api/usuarios/\\d+")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.nome").value("Ryan"))
				.andExpect(jsonPath("$.email").value("ryan@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"))
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.senha").doesNotExist())
				.andExpect(jsonPath("$.senhaHash").doesNotExist());

		String senhaHash = jdbcTemplate.queryForObject(
				"SELECT senha_hash FROM tb_usuarios WHERE email = 'ryan@example.com'",
				String.class);
		assertNotEquals("senha-segura", senhaHash);
		assertTrue(senhaHash.startsWith("$2"));
	}

	@Test
	void deveConsultarUsuarioPeloEnderecoInformadoNoCadastro() throws Exception {
		Long id = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie jwt = apoio.autenticar("ryan@example.com");

		mockMvc.perform(get("/api/usuarios/{id}", id).cookie(jwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Ryan"))
				.andExpect(jsonPath("$.email").value("ryan@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"))
				.andExpect(jsonPath("$.senha").doesNotExist())
				.andExpect(jsonPath("$.senhaHash").doesNotExist());
	}

	@Test
	void deveListarUsuariosSomenteParaAdministracaoSemExporSenha() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		apoio.cadastrarTutor("Ana", "ana@example.com");
		Cookie jwtAdministrador = autenticarAdministrador();

		mockMvc.perform(get("/api/usuarios").cookie(jwtAdministrador))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[*].senha").doesNotExist())
				.andExpect(jsonPath("$[*].senhaHash").doesNotExist());
	}

	@Test
	void deveRetornarNaoEncontradoParaUsuarioInexistenteConsultadoPelaAdministracao() throws Exception {
		Cookie jwtAdministrador = autenticarAdministrador();

		mockMvc.perform(get("/api/usuarios/999999").cookie(jwtAdministrador))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar o usuário com id 999999."));
	}

	@Test
	void deveRejeitarDadosInvalidos() throws Exception {
		mockMvc.perform(apoio.comCsrf(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "",
						  "email": "email-invalido",
						  "senha": "123"
						}
						""")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erro").value("Dados inválidos"))
				.andExpect(jsonPath("$.campos.nome").exists())
				.andExpect(jsonPath("$.campos.email").exists())
				.andExpect(jsonPath("$.campos.senha").exists());
	}

	@Test
	void deveRejeitarEmailDuplicado() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");

		mockMvc.perform(apoio.comCsrf(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(apoio.usuarioValido("Outro Ryan", "RYAN@EXAMPLE.COM"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.erro").value("E-mail já cadastrado"));
	}

	@Test
	void deveAtualizarNomeEEmailDoProprioTutorSemAlterarPerfilOuSenha() throws Exception {
		Long id = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie jwt = apoio.autenticar("ryan@example.com");
		String senhaAntes = jdbcTemplate.queryForObject(
				"SELECT senha_hash FROM tb_usuarios WHERE id_usuario = ?",
				String.class,
				id);

		mockMvc.perform(apoio.comCsrf(put("/api/usuarios/{id}", id)
				.cookie(jwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "  Ryan Atualizado  ",
						  "email": "NOVO@EXAMPLE.COM",
						  "perfil": "ADMIN",
						  "senha": "outra-senha",
						  "ativo": false
						}
						""")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.nome").value("Ryan Atualizado"))
				.andExpect(jsonPath("$.email").value("novo@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"))
				.andExpect(jsonPath("$.ativo").value(true));

		String senhaDepois = jdbcTemplate.queryForObject(
				"SELECT senha_hash FROM tb_usuarios WHERE id_usuario = ?",
				String.class,
				id);
		assertEquals(senhaAntes, senhaDepois);

		mockMvc.perform(get("/api/autenticacao/usuario-atual").cookie(jwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Ryan Atualizado"))
				.andExpect(jsonPath("$.email").value("novo@example.com"));
	}

	@Test
	void deveRejeitarAtualizacaoDeOutroTutor() throws Exception {
		Long idRyan = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		apoio.cadastrarTutor("Ana", "ana@example.com");
		Cookie jwtAna = apoio.autenticar("ana@example.com");

		mockMvc.perform(apoio.comCsrf(put("/api/usuarios/{id}", idRyan)
				.cookie(jwtAna)
				.contentType(MediaType.APPLICATION_JSON)
				.content(atualizacaoValida("Ryan", "ryan@example.com"))))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveRejeitarAtualizacaoComDadosInvalidosOuEmailDuplicado() throws Exception {
		Long id = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		apoio.cadastrarTutor("Ana", "ana@example.com");
		Cookie jwt = apoio.autenticar("ryan@example.com");

		mockMvc.perform(apoio.comCsrf(put("/api/usuarios/{id}", id)
				.cookie(jwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content(atualizacaoValida("", "email-invalido"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.nome").exists())
				.andExpect(jsonPath("$.campos.email").exists());

		mockMvc.perform(apoio.comCsrf(put("/api/usuarios/{id}", id)
				.cookie(jwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content(atualizacaoValida("Ryan", "ANA@EXAMPLE.COM"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.erro").value("E-mail já cadastrado"));
	}

	@Test
	void deveInativarTutorPreservarRegistroERevogarJwt() throws Exception {
		Long id = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie jwt = apoio.autenticar("ryan@example.com");

		mockMvc.perform(apoio.comCsrf(delete("/api/usuarios/{id}", id)
				.cookie(jwt)))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge("PETHOTEL_TOKEN", 0));
		entityManager.flush();

		Boolean ativo = jdbcTemplate.queryForObject(
				"SELECT ativo FROM tb_usuarios WHERE id_usuario = ?",
				Boolean.class,
				id);
		Long tokensRevogados = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_tokens_revogados WHERE id_usuario = ?",
				Long.class,
				id);
		assertEquals(false, ativo);
		assertEquals(1L, tokensRevogados);

		mockMvc.perform(get("/api/especies").cookie(jwt))
				.andExpect(status().isUnauthorized());
	}

	private Cookie autenticarAdministrador() throws Exception {
		usuarioService.garantirAdministradorInicial(
				"Administrador",
				"admin@pethotel.com",
				"senha-segura");
		return apoio.autenticar("admin@pethotel.com");
	}

	private String atualizacaoValida(String nome, String email) {
		return """
				{
				  "nome": "%s",
				  "email": "%s"
				}
				""".formatted(nome, email);
	}
}
