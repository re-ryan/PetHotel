package br.edu.infnet.pethotel.api.anfitriao;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnfitriaoControllerIntegrationTests {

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
	void administracaoDeveCadastrarAnfitriaoComContaProtegida() throws Exception {
		Cookie administrador = autenticarAdministrador();

		mockMvc.perform(apoio.comCsrf(post("/api/anfitrioes")
				.cookie(administrador)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anfitriaoValido("RESPONSAVEL@EXAMPLE.COM"))))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/api/anfitrioes/\\d+")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.idUsuario").isNumber())
				.andExpect(jsonPath("$.nome").value("Ana Responsável"))
				.andExpect(jsonPath("$.email").value("responsavel@example.com"))
				.andExpect(jsonPath("$.nomePublico").value("Cantinho da Ana"))
				.andExpect(jsonPath("$.tipo").value("PET_SITTER"))
				.andExpect(jsonPath("$.telefone").value("(21) 99999-9999"))
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.senha").doesNotExist())
				.andExpect(jsonPath("$.senhaHash").doesNotExist());
		entityManager.flush();

		String senhaHash = jdbcTemplate.queryForObject(
				"SELECT senha_hash FROM tb_usuarios WHERE email = 'responsavel@example.com'",
				String.class);
		assertNotEquals("senha-segura", senhaHash);
		assertTrue(senhaHash.startsWith("$2"));

		apoio.autenticar("responsavel@example.com");
	}

	@Test
	void administracaoDeveListarConsultarEAtualizarAnfitrioes() throws Exception {
		Cookie administrador = autenticarAdministrador();
		Long id = cadastrarAnfitriao(administrador, "responsavel@example.com");

		mockMvc.perform(get("/api/anfitrioes").cookie(administrador))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(id));

		mockMvc.perform(get("/api/anfitrioes/{id}", id).cookie(administrador))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nomePublico").value("Cantinho da Ana"));

		mockMvc.perform(apoio.comCsrf(put("/api/anfitrioes/{id}", id)
				.cookie(administrador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Ana Atualizada",
						  "email": "NOVO@EXAMPLE.COM",
						  "nomePublico": "Casa da Ana",
						  "tipo": "HOTEL",
						  "telefone": "(21) 98888-8888",
						  "descricao": "Hospedagem familiar."
						}
						""")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.nome").value("Ana Atualizada"))
				.andExpect(jsonPath("$.email").value("novo@example.com"))
				.andExpect(jsonPath("$.nomePublico").value("Casa da Ana"))
				.andExpect(jsonPath("$.tipo").value("HOTEL"));
	}

	@Test
	void administracaoDeveInativarEReativarSemRevalidarJwtAntigo() throws Exception {
		Cookie administrador = autenticarAdministrador();
		Long id = cadastrarAnfitriao(administrador, "responsavel@example.com");
		Cookie jwtAntigo = apoio.autenticar("responsavel@example.com");

		mockMvc.perform(apoio.comCsrf(put("/api/anfitrioes/{id}/ativacao", id)
				.cookie(administrador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":false}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ativo").value(false));

		mockMvc.perform(get("/api/especies").cookie(jwtAntigo))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(apoio.comCsrf(put("/api/anfitrioes/{id}/ativacao", id)
				.cookie(administrador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":true}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ativo").value(true));

		mockMvc.perform(get("/api/especies").cookie(jwtAntigo))
				.andExpect(status().isUnauthorized());
		apoio.autenticar("responsavel@example.com");
	}

	@Test
	void deveRestringirGestaoDeAnfitrioesAAdministracao() throws Exception {
		apoio.cadastrarTutor("Tutor", "tutor@example.com");
		Cookie tutor = apoio.autenticar("tutor@example.com");

		mockMvc.perform(get("/api/anfitrioes"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/anfitrioes").cookie(tutor))
				.andExpect(status().isForbidden());

		mockMvc.perform(apoio.comCsrf(post("/api/anfitrioes")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anfitriaoValido("responsavel@example.com"))))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveRejeitarDadosInvalidosEEmailDuplicado() throws Exception {
		Cookie administrador = autenticarAdministrador();
		apoio.cadastrarTutor("Tutor", "existente@example.com");

		mockMvc.perform(apoio.comCsrf(post("/api/anfitrioes")
				.cookie(administrador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "",
						  "email": "inválido",
						  "senha": "123",
						  "nomePublico": "",
						  "tipo": null,
						  "telefone": "1"
						}
						""")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.nome").exists())
				.andExpect(jsonPath("$.campos.email").exists())
				.andExpect(jsonPath("$.campos.senha").exists())
				.andExpect(jsonPath("$.campos.nomePublico").exists())
				.andExpect(jsonPath("$.campos.tipo").exists())
				.andExpect(jsonPath("$.campos.telefone").exists());

		mockMvc.perform(apoio.comCsrf(post("/api/anfitrioes")
				.cookie(administrador)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anfitriaoValido("EXISTENTE@EXAMPLE.COM"))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.erro").value("E-mail já cadastrado"));
	}

	@Test
	void deveRetornarNaoEncontradoParaAnfitriaoInexistente() throws Exception {
		Cookie administrador = autenticarAdministrador();

		mockMvc.perform(get("/api/anfitrioes/999999").cookie(administrador))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar o anfitrião com id 999999."));
	}

	private Cookie autenticarAdministrador() throws Exception {
		usuarioService.garantirAdministradorInicial(
				"Administrador",
				"admin@pethotel.com",
				"senha-segura");
		return apoio.autenticar("admin@pethotel.com");
	}

	private Long cadastrarAnfitriao(Cookie administrador, String email) throws Exception {
		MvcResult resultado = mockMvc.perform(apoio.comCsrf(post("/api/anfitrioes")
				.cookie(administrador)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anfitriaoValido(email))))
				.andExpect(status().isCreated())
				.andReturn();
		String localizacao = resultado.getResponse().getHeader("Location");
		return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
	}

	private String anfitriaoValido(String email) {
		return """
				{
				  "nome": "Ana Responsável",
				  "email": "%s",
				  "senha": "senha-segura",
				  "nomePublico": "Cantinho da Ana",
				  "tipo": "PET_SITTER",
				  "telefone": "(21) 99999-9999",
				  "descricao": "Cuidado individual para cães e gatos."
				}
				""".formatted(email);
	}
}
