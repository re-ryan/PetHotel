package br.edu.infnet.pethotel.api.anuncio;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import br.edu.infnet.pethotel.aplicacao.AnfitriaoService;
import br.edu.infnet.pethotel.aplicacao.UsuarioService;
import br.edu.infnet.pethotel.modelo.TipoAnfitriao;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnuncioControllerIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private AnfitriaoService anfitriaoService;

	@Autowired
	private UsuarioService usuarioService;

	private ApoioAutenticacao apoio;

	@BeforeEach
	void prepararApoio() {
		apoio = new ApoioAutenticacao(mockMvc);
	}

	@Test
	void anfitriaoDeveCadastrarAnuncioVinculadoAoProprioPerfil() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");

		mockMvc.perform(apoio.comCsrf(post("/api/anuncios")
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anuncioValido("Recanto da Nina"))))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/api/anuncios/\\d+")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.nome").value("Recanto da Nina"))
				.andExpect(jsonPath("$.tipoServico").value("PET_SITTING"))
				.andExpect(jsonPath("$.cidade").value("Niterói"))
				.andExpect(jsonPath("$.estado").value("RJ"))
				.andExpect(jsonPath("$.capacidadeMaxima").value(3))
				.andExpect(jsonPath("$.valorDiaria").value(95.50))
				.andExpect(jsonPath("$.disponivel").value(true))
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.especiesAceitas.length()").value(2))
				.andExpect(jsonPath("$.especiesAceitas[0].nome").value("Cão"))
				.andExpect(jsonPath("$.especiesAceitas[1].nome").value("Gato"))
				.andExpect(jsonPath("$.idAnfitriao").doesNotExist())
				.andExpect(jsonPath("$.idUsuario").doesNotExist());
		entityManager.flush();

		Long idUsuario = jdbcTemplate.queryForObject(
				"SELECT id_usuario FROM tb_usuarios WHERE email = 'ana@example.com'",
				Long.class);
		Long idUsuarioDoAnuncio = jdbcTemplate.queryForObject("""
				SELECT af.id_usuario
				FROM tb_anuncios a
				JOIN tb_anfitrioes af ON af.id_anfitriao = a.id_anfitriao
				WHERE a.nome = 'Recanto da Nina'
				""", Long.class);
		Integer especies = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_anuncio_especies",
				Integer.class);
		assertEquals(idUsuario, idUsuarioDoAnuncio);
		assertEquals(2, especies);
	}

	@Test
	void anfitriaoDeveListarConsultarEAtualizarSomentePropriosAnuncios() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Long id = cadastrarAnuncio(anfitriao, "Recanto da Nina");

		mockMvc.perform(get("/api/anuncios").cookie(anfitriao))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(id));

		mockMvc.perform(get("/api/anuncios/{id}", id).cookie(anfitriao))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Recanto da Nina"));

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}", id)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "Casa da Ana",
						  "descricao": "Hospedagem familiar para cães.",
						  "tipoServico": "HOTEL",
						  "cidade": "São Paulo",
						  "estado": "sp",
						  "capacidadeMaxima": 5,
						  "valorDiaria": 120.00,
						  "idEspecies": [1]
						}
						""")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.nome").value("Casa da Ana"))
				.andExpect(jsonPath("$.tipoServico").value("HOTEL"))
				.andExpect(jsonPath("$.estado").value("SP"))
				.andExpect(jsonPath("$.especiesAceitas.length()").value(1))
				.andExpect(jsonPath("$.especiesAceitas[0].id").value(1));
	}

	@Test
	void anfitriaoNaoDeveAcessarAnuncioDeOutroAnfitriao() throws Exception {
		Cookie ana = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Cookie bia = cadastrarEAutenticarAnfitriao("bia@example.com", "Casa da Bia");
		Long idAnuncioBia = cadastrarAnuncio(bia, "Espaço da Bia");

		mockMvc.perform(get("/api/anuncios/{id}", idAnuncioBia).cookie(ana))
				.andExpect(status().isNotFound());

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}", idAnuncioBia)
				.cookie(ana)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anuncioValido("Tentativa"))))
				.andExpect(status().isNotFound());

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/disponibilidade", idAnuncioBia)
				.cookie(ana)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"disponivel\":false}")))
				.andExpect(status().isNotFound());
	}

	@Test
	void anfitriaoDeveControlarDisponibilidadeEAtivacaoDoAnuncio() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Long id = cadastrarAnuncio(anfitriao, "Recanto da Nina");

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/disponibilidade", id)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"disponivel\":false}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disponivel").value(false))
				.andExpect(jsonPath("$.ativo").value(true));

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/ativacao", id)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":false}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disponivel").value(false))
				.andExpect(jsonPath("$.ativo").value(false));

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/disponibilidade", id)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"disponivel\":true}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.disponivel").value(true));

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/ativacao", id)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":true}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ativo").value(true));
	}

	@Test
	void deveValidarDadosEExigirEspeciesAtivas() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");

		mockMvc.perform(apoio.comCsrf(post("/api/anuncios")
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "nome": "",
						  "descricao": "",
						  "tipoServico": null,
						  "cidade": "",
						  "estado": "X",
						  "capacidadeMaxima": 0,
						  "valorDiaria": 0,
						  "idEspecies": []
						}
						""")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.nome").exists())
				.andExpect(jsonPath("$.campos.descricao").exists())
				.andExpect(jsonPath("$.campos.tipoServico").exists())
				.andExpect(jsonPath("$.campos.cidade").exists())
				.andExpect(jsonPath("$.campos.estado").exists())
				.andExpect(jsonPath("$.campos.capacidadeMaxima").exists())
				.andExpect(jsonPath("$.campos.valorDiaria").exists())
				.andExpect(jsonPath("$.campos.idEspecies").exists());

		mockMvc.perform(apoio.comCsrf(post("/api/anuncios")
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anuncioComEspecies("Espécie inexistente", "[999999]"))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar a espécie com id 999999."));

		jdbcTemplate.update("UPDATE tb_especies SET ativo = FALSE WHERE id_especie = 1");
		mockMvc.perform(apoio.comCsrf(post("/api/anuncios")
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anuncioComEspecies("Espécie inativa", "[1]"))))
				.andExpect(status().isNotFound());
	}

	@Test
	void deveRestringirGestaoDeAnunciosAoPerfilAnfitriao() throws Exception {
		apoio.cadastrarTutor("Tutor", "tutor@example.com");
		Cookie tutor = apoio.autenticar("tutor@example.com");
		usuarioService.garantirAdministradorInicial(
				"Administrador",
				"admin@pethotel.com",
				"senha-segura");
		Cookie administrador = apoio.autenticar("admin@pethotel.com");

		mockMvc.perform(get("/api/anuncios"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/anuncios").cookie(tutor))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/anuncios").cookie(administrador))
				.andExpect(status().isForbidden());
	}

	private Cookie cadastrarEAutenticarAnfitriao(String email, String nomePublico) throws Exception {
		anfitriaoService.cadastrar(
				"Responsável",
				email,
				"senha-segura",
				nomePublico,
				TipoAnfitriao.PET_SITTER,
				"(21) 99999-9999",
				"Cuidado familiar.");
		return apoio.autenticar(email);
	}

	private Long cadastrarAnuncio(Cookie anfitriao, String nome) throws Exception {
		MvcResult resultado = mockMvc.perform(apoio.comCsrf(post("/api/anuncios")
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content(anuncioValido(nome))))
				.andExpect(status().isCreated())
				.andReturn();
		String localizacao = resultado.getResponse().getHeader("Location");
		return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
	}

	private String anuncioValido(String nome) {
		return anuncioComEspecies(nome, "[2, 1]");
	}

	private String anuncioComEspecies(String nome, String idsEspecies) {
		return """
				{
				  "nome": "%s",
				  "descricao": "Cuidado individual em ambiente familiar.",
				  "tipoServico": "PET_SITTING",
				  "cidade": "Niterói",
				  "estado": "rj",
				  "capacidadeMaxima": 3,
				  "valorDiaria": 95.50,
				  "idEspecies": %s
				}
				""".formatted(nome, idsEspecies);
	}
}
