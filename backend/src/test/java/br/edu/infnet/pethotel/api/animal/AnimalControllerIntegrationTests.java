package br.edu.infnet.pethotel.api.animal;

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
import br.edu.infnet.pethotel.aplicacao.UsuarioService;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AnimalControllerIntegrationTests {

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
	void tutorDeveCadastrarAnimalVinculadoAPropriaConta() throws Exception {
		Long idTutor = apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie tutor = apoio.autenticar("ryan@example.com");

		mockMvc.perform(apoio.comCsrf(post("/api/animais")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content(animalValido("Nina", 1))))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/api/animais/\\d+")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.idEspecie").value(1))
				.andExpect(jsonPath("$.especie").value("Cão"))
				.andExpect(jsonPath("$.nome").value("Nina"))
				.andExpect(jsonPath("$.raca").value("Vira-lata"))
				.andExpect(jsonPath("$.pesoKg").value(12.4))
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.idTutor").doesNotExist());
		entityManager.flush();

		Long tutorPersistido = jdbcTemplate.queryForObject(
				"SELECT id_tutor FROM tb_animais WHERE nome = 'Nina'",
				Long.class);
		assertEquals(idTutor, tutorPersistido);
	}

	@Test
	void tutorDeveListarConsultarEAtualizarSomentePropriosAnimais() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie tutor = apoio.autenticar("ryan@example.com");
		Long id = cadastrarAnimal(tutor, "Nina", 1);

		mockMvc.perform(get("/api/animais").cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(id));

		mockMvc.perform(get("/api/animais/{id}", id).cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Nina"));

		mockMvc.perform(apoio.comCsrf(put("/api/animais/{id}", id)
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "idEspecie": 2,
						  "nome": "Nina Atualizada",
						  "raca": "Sem raça definida",
						  "dataNascimento": "2021-05-12",
						  "pesoKg": 4.75,
						  "restricoesAlimentares": "Ração específica",
						  "necessidadesEspeciais": "",
						  "medicamentos": "",
						  "instrucoesCuidado": "Manter em ambiente calmo",
						  "observacoes": "Dócil"
						}
						""")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.nome").value("Nina Atualizada"))
				.andExpect(jsonPath("$.idEspecie").value(2))
				.andExpect(jsonPath("$.especie").value("Gato"))
				.andExpect(jsonPath("$.necessidadesEspeciais").doesNotExist());
	}

	@Test
	void tutorNaoDeveAcessarAnimalDeOutroTutor() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		apoio.cadastrarTutor("Ana", "ana@example.com");
		Cookie ryan = apoio.autenticar("ryan@example.com");
		Cookie ana = apoio.autenticar("ana@example.com");
		Long idAnimalAna = cadastrarAnimal(ana, "Luna", 2);

		mockMvc.perform(get("/api/animais/{id}", idAnimalAna).cookie(ryan))
				.andExpect(status().isNotFound());

		mockMvc.perform(apoio.comCsrf(put("/api/animais/{id}", idAnimalAna)
				.cookie(ryan)
				.contentType(MediaType.APPLICATION_JSON)
				.content(animalValido("Tentativa", 1))))
				.andExpect(status().isNotFound());
	}

	@Test
	void tutorDeveInativarEReativarProprioAnimal() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie tutor = apoio.autenticar("ryan@example.com");
		Long id = cadastrarAnimal(tutor, "Nina", 1);

		mockMvc.perform(apoio.comCsrf(put("/api/animais/{id}/ativacao", id)
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":false}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ativo").value(false));

		mockMvc.perform(get("/api/animais").cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].ativo").value(false));

		mockMvc.perform(apoio.comCsrf(put("/api/animais/{id}/ativacao", id)
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":true}")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ativo").value(true));
	}

	@Test
	void deveValidarDadosEExigirEspecieAtiva() throws Exception {
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie tutor = apoio.autenticar("ryan@example.com");

		mockMvc.perform(apoio.comCsrf(post("/api/animais")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "idEspecie": null,
						  "nome": "",
						  "dataNascimento": "2099-01-01",
						  "pesoKg": 0
						}
						""")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.idEspecie").exists())
				.andExpect(jsonPath("$.campos.nome").exists())
				.andExpect(jsonPath("$.campos.dataNascimento").exists())
				.andExpect(jsonPath("$.campos.pesoKg").exists());

		mockMvc.perform(apoio.comCsrf(post("/api/animais")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content(animalValido("Nina", 999999))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar a espécie com id 999999."));

		jdbcTemplate.update("UPDATE tb_especies SET ativo = FALSE WHERE id_especie = 1");
		mockMvc.perform(apoio.comCsrf(post("/api/animais")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content(animalValido("Nina", 1))))
				.andExpect(status().isNotFound());
	}

	@Test
	void deveRestringirAnimaisAoPerfilTutor() throws Exception {
		usuarioService.garantirAdministradorInicial(
				"Administrador",
				"admin@pethotel.com",
				"senha-segura");
		Cookie administrador = apoio.autenticar("admin@pethotel.com");

		mockMvc.perform(get("/api/animais"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/animais").cookie(administrador))
				.andExpect(status().isForbidden());
	}

	private Long cadastrarAnimal(Cookie tutor, String nome, long idEspecie) throws Exception {
		MvcResult resultado = mockMvc.perform(apoio.comCsrf(post("/api/animais")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content(animalValido(nome, idEspecie))))
				.andExpect(status().isCreated())
				.andReturn();
		String localizacao = resultado.getResponse().getHeader("Location");
		return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
	}

	private String animalValido(String nome, long idEspecie) {
		return """
				{
				  "idEspecie": %d,
				  "nome": "%s",
				  "raca": "Vira-lata",
				  "dataNascimento": "2020-01-10",
				  "pesoKg": 12.40,
				  "restricoesAlimentares": "Sem frango",
				  "necessidadesEspeciais": "",
				  "medicamentos": "",
				  "instrucoesCuidado": "Passeio duas vezes ao dia",
				  "observacoes": "Dócil"
				}
				""".formatted(idEspecie, nome);
	}
}
