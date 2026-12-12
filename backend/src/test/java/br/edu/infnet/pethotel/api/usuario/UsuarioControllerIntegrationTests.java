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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UsuarioControllerIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void deveCadastrarTutorComSenhaProtegida() throws Exception {
		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido("Ryan", "RYAN@EXAMPLE.COM")))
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
		MvcResult cadastro = mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido("Ryan", "ryan@example.com")))
				.andExpect(status().isCreated())
				.andReturn();

		String localizacao = cadastro.getResponse().getHeader("Location");
		assertNotNull(localizacao);

		mockMvc.perform(get(localizacao))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Ryan"))
				.andExpect(jsonPath("$.email").value("ryan@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"))
				.andExpect(jsonPath("$.senha").doesNotExist())
				.andExpect(jsonPath("$.senhaHash").doesNotExist());
	}

	@Test
	void deveListarUsuariosSemExporSenha() throws Exception {
		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido("Ryan", "ryan@example.com")))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido("Ana", "ana@example.com")))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/usuarios"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].nome").value("Ana"))
				.andExpect(jsonPath("$[1].nome").value("Ryan"))
				.andExpect(jsonPath("$[*].senha").doesNotExist())
				.andExpect(jsonPath("$[*].senhaHash").doesNotExist());
	}

	@Test
	void deveRetornarNaoEncontradoParaUsuarioInexistente() throws Exception {
		mockMvc.perform(get("/api/usuarios/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar o usuário com id 999999."));
	}

	@Test
	void deveRejeitarDadosInvalidos() throws Exception {
		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "",
						  "email": "email-invalido",
						  "senha": "123"
						}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erro").value("Dados inválidos"))
				.andExpect(jsonPath("$.campos.nome").exists())
				.andExpect(jsonPath("$.campos.email").exists())
				.andExpect(jsonPath("$.campos.senha").exists());
	}

	@Test
	void deveRejeitarEmailDuplicado() throws Exception {
		String usuario = usuarioValido("Ryan", "ryan@example.com");

		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuario))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido("Outro Ryan", "RYAN@EXAMPLE.COM")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.erro").value("E-mail já cadastrado"));
	}

	@Test
	void deveAtualizarNomeEEmailDoTutorSemAlterarPerfilOuSenha() throws Exception {
		Long id = cadastrarTutorERetornarId("Ryan", "ryan@example.com");
		String senhaAntes = jdbcTemplate.queryForObject(
				"SELECT senha_hash FROM tb_usuarios WHERE id_usuario = ?",
				String.class,
				id);

		mockMvc.perform(put("/api/usuarios/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "  Ryan Atualizado  ",
						  "email": "NOVO@EXAMPLE.COM",
						  "perfil": "ADMIN",
						  "senha": "outra-senha",
						  "ativo": false
						}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.nome").value("Ryan Atualizado"))
				.andExpect(jsonPath("$.email").value("novo@example.com"))
				.andExpect(jsonPath("$.perfil").value("TUTOR"))
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.senha").doesNotExist())
				.andExpect(jsonPath("$.senhaHash").doesNotExist());

		String senhaDepois = jdbcTemplate.queryForObject(
				"SELECT senha_hash FROM tb_usuarios WHERE id_usuario = ?",
				String.class,
				id);
		assertEquals(senhaAntes, senhaDepois);
	}

	@Test
	void deveRejeitarAtualizacaoComDadosInvalidos() throws Exception {
		Long id = cadastrarTutorERetornarId("Ryan", "ryan@example.com");

		mockMvc.perform(put("/api/usuarios/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "",
						  "email": "email-invalido"
						}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.nome").exists())
				.andExpect(jsonPath("$.campos.email").exists());
	}

	@Test
	void deveRejeitarAtualizacaoComEmailDeOutroUsuario() throws Exception {
		Long id = cadastrarTutorERetornarId("Ryan", "ryan@example.com");
		cadastrarTutorERetornarId("Ana", "ana@example.com");

		mockMvc.perform(put("/api/usuarios/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content(atualizacaoValida("Ryan", "ANA@EXAMPLE.COM")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.erro").value("E-mail já cadastrado"));
	}

	@Test
	void deveRetornarNaoEncontradoAoAtualizarTutorInexistente() throws Exception {
		mockMvc.perform(put("/api/usuarios/999999")
				.contentType(MediaType.APPLICATION_JSON)
				.content(atualizacaoValida("Ryan", "ryan@example.com")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar o tutor com id 999999."));
	}

	@Test
	void deveInativarTutorSemRemoverSeuRegistro() throws Exception {
		Long id = cadastrarTutorERetornarId("Ryan", "ryan@example.com");

		mockMvc.perform(delete("/api/usuarios/{id}", id))
				.andExpect(status().isNoContent());

		mockMvc.perform(delete("/api/usuarios/{id}", id))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/usuarios/{id}", id))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/usuarios"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		Boolean ativo = jdbcTemplate.queryForObject(
				"SELECT ativo FROM tb_usuarios WHERE id_usuario = ?",
				Boolean.class,
				id);
		assertEquals(false, ativo);
	}

	@Test
	void deveRetornarNaoEncontradoAoInativarTutorInexistente() throws Exception {
		mockMvc.perform(delete("/api/usuarios/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar o tutor com id 999999."));
	}

	private Long cadastrarTutorERetornarId(String nome, String email) throws Exception {
		MvcResult cadastro = mockMvc.perform(post("/api/usuarios")
				.contentType(MediaType.APPLICATION_JSON)
				.content(usuarioValido(nome, email)))
				.andExpect(status().isCreated())
				.andReturn();

		String localizacao = cadastro.getResponse().getHeader("Location");
		assertNotNull(localizacao);
		return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
	}

	private String atualizacaoValida(String nome, String email) {
		return """
				{
				  "nome": "%s",
				  "email": "%s"
				}
				""".formatted(nome, email);
	}

	private String usuarioValido(String nome, String email) {
		return """
				{
				  "nome": "%s",
				  "email": "%s",
				  "senha": "senha-segura",
				  "perfil": "PRESTADOR"
				}
				""".formatted(nome, email);
	}
}
