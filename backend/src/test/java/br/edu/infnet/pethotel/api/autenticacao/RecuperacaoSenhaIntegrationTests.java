package br.edu.infnet.pethotel.api.autenticacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.ApoioAutenticacao;
import br.edu.infnet.pethotel.aplicacao.EnvioRecuperacaoSenha;
import jakarta.servlet.http.Cookie;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest
@AutoConfigureMockMvc
@Import(RecuperacaoSenhaIntegrationTests.ConfiguracaoEnvioTeste.class)
@Transactional
class RecuperacaoSenhaIntegrationTests {

	private static final String SOLICITACOES = "/api/autenticacao/recuperacao-senha/solicitacoes";
	private static final String REDEFINICOES = "/api/autenticacao/recuperacao-senha/redefinicoes";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private CapturadorEnvio capturador;

	@PersistenceContext
	private EntityManager entityManager;

	private ApoioAutenticacao apoio;

	@BeforeEach
	void preparar() {
		apoio = new ApoioAutenticacao(mockMvc);
		capturador.limpar();
	}

	@Test
	void deveExigirCsrfNaSolicitacaoPublica() throws Exception {
		mockMvc.perform(post(SOLICITACOES)
				.contentType(MediaType.APPLICATION_JSON)
				.content(solicitacao("ryan@example.com")))
				.andExpect(status().isForbidden());
	}

	@Test
	void deveResponderIgualParaEmailCadastradoOuDesconhecido() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");

		MvcResult cadastrado = solicitar("ryan@example.com");
		assertNotNull(capturador.token);
		capturador.limpar();
		MvcResult desconhecido = solicitar("desconhecido@example.com");

		assertEquals(cadastrado.getResponse().getStatus(), desconhecido.getResponse().getStatus());
		assertEquals(cadastrado.getResponse().getContentAsString(),
				desconhecido.getResponse().getContentAsString());
		assertNull(capturador.token);
	}

	@Test
	void devePersistirSomenteHashETemporizarNovasSolicitacoes() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");

		solicitar("RYAN@EXAMPLE.COM");
		String token = capturador.token;
		String hashPersistido = jdbcTemplate.queryForObject(
				"SELECT token_hash FROM tb_recuperacoes_senha",
				String.class);

		assertNotNull(token);
		assertEquals(43, token.length());
		assertEquals(64, hashPersistido.length());
		assertNotEquals(token, hashPersistido);
		assertFalse(hashPersistido.contains(token));

		solicitar("ryan@example.com");
		Integer quantidade = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_recuperacoes_senha",
				Integer.class);
		assertEquals(1, quantidade);
		assertEquals(1, capturador.quantidadeEnvios);
	}

	@Test
	void deveRedefinirSenhaUmaVezEInvalidarJwtAnterior() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie jwtAnterior = apoio.autenticar("ryan@example.com");
		solicitar("ryan@example.com");
		String token = capturador.token;

		redefinir(token, "nova-senha-segura")
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/especies").cookie(jwtAnterior))
				.andExpect(status().isUnauthorized());
		login("ryan@example.com", "senha-segura")
				.andExpect(status().isUnauthorized());
		login("ryan@example.com", "nova-senha-segura")
				.andExpect(status().isOk());
		redefinir(token, "outra-senha-segura")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem")
						.value("O link de recuperação é inválido ou expirou."));
	}

	@Test
	void deveRejeitarTokenExpiradoComMensagemGenerica() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		solicitar("ryan@example.com");
		String token = capturador.token;
		jdbcTemplate.update("""
				UPDATE tb_recuperacoes_senha
				SET criado_em = DATEADD('MINUTE', -2, CURRENT_TIMESTAMP),
				    expira_em = DATEADD('MINUTE', -1, CURRENT_TIMESTAMP)
				""");
		entityManager.clear();

		redefinir(token, "nova-senha-segura")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem")
						.value("O link de recuperação é inválido ou expirou."));
		redefinir("token-que-nao-existe", "nova-senha-segura")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem")
						.value("O link de recuperação é inválido ou expirou."));
	}

	@Test
	void deveManterRespostaGenericaQuandoEntregaFalha() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		capturador.falhar = true;

		solicitar("ryan@example.com");

		Boolean tokenInutilizado = jdbcTemplate.queryForObject(
				"SELECT usado_em IS NOT NULL FROM tb_recuperacoes_senha",
				Boolean.class);
		assertTrue(tokenInutilizado);
	}

	private MvcResult solicitar(String email) throws Exception {
		return mockMvc.perform(apoio.comCsrf(post(SOLICITACOES)
				.contentType(MediaType.APPLICATION_JSON)
				.content(solicitacao(email))))
				.andExpect(status().isAccepted())
				.andReturn();
	}

	private org.springframework.test.web.servlet.ResultActions redefinir(
			String token,
			String novaSenha) throws Exception {
		return mockMvc.perform(apoio.comCsrf(post(REDEFINICOES)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "token": "%s",
						  "novaSenha": "%s"
						}
						""".formatted(token, novaSenha))));
	}

	private org.springframework.test.web.servlet.ResultActions login(
			String email,
			String senha) throws Exception {
		return mockMvc.perform(apoio.comCsrf(post("/api/autenticacao/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "email": "%s",
						  "senha": "%s"
						}
						""".formatted(email, senha))));
	}

	private String solicitacao(String email) {
		return """
				{
				  "email": "%s"
				}
				""".formatted(email);
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ConfiguracaoEnvioTeste {

		@Bean
		@Primary
		CapturadorEnvio capturadorEnvio() {
			return new CapturadorEnvio();
		}
	}

	static class CapturadorEnvio implements EnvioRecuperacaoSenha {

		private String token;
		private int quantidadeEnvios;
		private boolean falhar;

		@Override
		public boolean estaDisponivel() {
			return true;
		}

		@Override
		public void enviar(String destinatario, String nome, String token) {
			quantidadeEnvios++;
			if (falhar) {
				throw new IllegalStateException("Falha simulada de entrega.");
			}
			this.token = token;
		}

		void limpar() {
			token = null;
			quantidadeEnvios = 0;
			falhar = false;
		}
	}
}
