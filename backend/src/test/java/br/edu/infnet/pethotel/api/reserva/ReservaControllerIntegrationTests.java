package br.edu.infnet.pethotel.api.reserva;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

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

import com.jayway.jsonpath.JsonPath;

import br.edu.infnet.pethotel.ApoioAutenticacao;
import br.edu.infnet.pethotel.aplicacao.AnfitriaoService;
import br.edu.infnet.pethotel.aplicacao.UsuarioService;
import br.edu.infnet.pethotel.modelo.TipoAnfitriao;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReservaControllerIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AnfitriaoService anfitriaoService;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private EntityManager entityManager;

	private ApoioAutenticacao apoio;

	@BeforeEach
	void prepararApoio() {
		apoio = new ApoioAutenticacao(mockMvc);
	}

	@Test
	void tutorDeveSolicitarListarEConsultarReservaComDiariaCongelada() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 3, "95.50", List.of(1L, 2L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idCao = cadastrarAnimal(tutor, "Nina", 1L);
		Long idGato = cadastrarAnimal(tutor, "Luna", 2L);
		LocalDate entrada = LocalDate.now().plusDays(1);
		LocalDate saida = entrada.plusDays(3);

		MvcResult criacao = solicitarReserva(tutor, idAnuncio, entrada, saida, idCao, idGato)
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/api/reservas/\\d+")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.idAnuncio").value(idAnuncio))
				.andExpect(jsonPath("$.nomeAnuncio").value("Recanto da Nina"))
				.andExpect(jsonPath("$.nomeAnfitriao").value("Cantinho da Ana"))
				.andExpect(jsonPath("$.quantidadeDiarias").value(3))
				.andExpect(jsonPath("$.status").value("PENDENTE"))
				.andExpect(jsonPath("$.valorTotal").value(573.00))
				.andExpect(jsonPath("$.animais.length()").value(2))
				.andExpect(jsonPath("$.animais[0].nome").value("Luna"))
				.andExpect(jsonPath("$.animais[0].valorDiaria").value(95.50))
				.andExpect(jsonPath("$.idTutor").doesNotExist())
				.andReturn();
		Long idReserva = ((Number) JsonPath.read(
				criacao.getResponse().getContentAsString(),
				"$.id")).longValue();

		atualizarValorDoAnuncio(anfitriao, idAnuncio, "120.00");

		mockMvc.perform(get("/api/reservas").cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(idReserva))
				.andExpect(jsonPath("$[0].valorTotal").value(573.00))
				.andExpect(jsonPath("$[0].animais[0].valorDiaria").value(95.50));

		mockMvc.perform(get("/api/reservas/{id}", idReserva).cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(idReserva))
				.andExpect(jsonPath("$.valorTotal").value(573.00));

		entityManager.flush();
		assertEquals(2, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_reserva_animais WHERE id_reserva = ?",
				Integer.class,
				idReserva));
		assertEquals("573.00", jdbcTemplate.queryForObject(
				"SELECT CAST(valor_total AS VARCHAR) FROM tb_reservas WHERE id_reserva = ?",
				String.class,
				idReserva));
	}

	@Test
	void deveRejeitarPeriodoESelecaoDeAnimaisInvalidos() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 3, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate amanha = LocalDate.now().plusDays(1);

		solicitarReserva(tutor, idAnuncio, LocalDate.now().minusDays(1), amanha, idAnimal)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.dataEntrada").exists());

		solicitarReserva(tutor, idAnuncio, amanha, amanha, idAnimal)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem", containsString("posterior")));

		mockMvc.perform(apoio.comCsrf(post("/api/reservas")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "idAnuncio": %d,
						  "dataEntrada": "%s",
						  "dataSaida": "%s",
						  "idsAnimais": []
						}
						""".formatted(idAnuncio, amanha, amanha.plusDays(1)))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.idsAnimais").exists());
	}

	@Test
	void deveRejeitarAnuncioPausadoOuInativo() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 3, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate entrada = LocalDate.now().plusDays(1);

		alterarSituacaoAnuncio(anfitriao, idAnuncio, "disponibilidade", false);
		solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idAnimal)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("pausado")));

		alterarSituacaoAnuncio(anfitriao, idAnuncio, "ativacao", false);
		solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idAnimal)
				.andExpect(status().isNotFound());
	}

	@Test
	void deveRejeitarAnimalAlheioInativoOuDeEspecieNaoAceita() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 3, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idCao = cadastrarAnimal(tutor, "Nina", 1L);
		Long idGato = cadastrarAnimal(tutor, "Luna", 2L);
		Cookie outroTutor = cadastrarEAutenticarTutor("Bia", "bia@example.com");
		Long idAnimalAlheio = cadastrarAnimal(outroTutor, "Toby", 1L);
		LocalDate entrada = LocalDate.now().plusDays(1);

		solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idGato)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem", containsString("espécies aceitas")));

		solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idAnimalAlheio)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem", containsString("tutor autenticado")));

		alterarAtivacaoAnimal(tutor, idCao, false);
		solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idCao)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem", containsString("não estão ativos")));
	}

	@Test
	void deveContabilizarAnimaisDeReservasSobrepostasNaCapacidade() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 2, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idNina = cadastrarAnimal(tutor, "Nina", 1L);
		Long idToby = cadastrarAnimal(tutor, "Toby", 1L);
		Cookie outroTutor = cadastrarEAutenticarTutor("Bia", "bia@example.com");
		Long idMel = cadastrarAnimal(outroTutor, "Mel", 1L);
		LocalDate entrada = LocalDate.now().plusDays(2);
		LocalDate saida = entrada.plusDays(3);

		solicitarReserva(tutor, idAnuncio, entrada, saida, idNina, idToby)
				.andExpect(status().isCreated());

		solicitarReserva(outroTutor, idAnuncio, entrada.plusDays(1), saida.plusDays(1), idMel)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("capacidade")));

		solicitarReserva(outroTutor, idAnuncio, saida, saida.plusDays(1), idMel)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.valorTotal").value(95.50));
	}

	@Test
	void deveImpedirReservaSobrepostaDoMesmoAnimalEmOutroAnuncio() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long primeiroAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 3, "95.50", List.of(1L));
		Long segundoAnuncio = cadastrarAnuncio(anfitriao, "Casa da Serra", 3, "80.00", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate entrada = LocalDate.now().plusDays(2);

		solicitarReserva(tutor, primeiroAnuncio, entrada, entrada.plusDays(3), idAnimal)
				.andExpect(status().isCreated());

		solicitarReserva(tutor, segundoAnuncio, entrada.plusDays(1), entrada.plusDays(4), idAnimal)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("já possuem reserva")));
	}

	@Test
	void deveRestringirReservasAoTutorProprietario() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 3, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate entrada = LocalDate.now().plusDays(1);
		MvcResult criacao = solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idAnimal)
				.andExpect(status().isCreated())
				.andReturn();
		Long idReserva = ((Number) JsonPath.read(
				criacao.getResponse().getContentAsString(),
				"$.id")).longValue();
		Cookie outroTutor = cadastrarEAutenticarTutor("Bia", "bia@example.com");

		mockMvc.perform(get("/api/reservas/{id}", idReserva).cookie(outroTutor))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/reservas"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/reservas").cookie(anfitriao))
				.andExpect(status().isForbidden());

		usuarioService.garantirAdministradorInicial("Administrador", "admin@pethotel.com", "senha-segura");
		Cookie administrador = apoio.autenticar("admin@pethotel.com");
		mockMvc.perform(get("/api/reservas").cookie(administrador))
				.andExpect(status().isForbidden());
	}

	@Test
	void anfitriaoDeveConfirmarRealizarCheckInEFinalizarReservaRecebida() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 2, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate entrada = LocalDate.now();
		MvcResult criacao = solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idAnimal)
				.andExpect(status().isCreated())
				.andReturn();
		Long idReserva = idDaResposta(criacao);

		mockMvc.perform(get("/api/reservas-recebidas").cookie(anfitriao))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(idReserva))
				.andExpect(jsonPath("$[0].nomeTutor").value("Ryan"))
				.andExpect(jsonPath("$[0].emailTutor").doesNotExist());

		acaoReservaRecebida(anfitriao, idReserva, "confirmacao")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CONFIRMADA"))
				.andExpect(jsonPath("$.checkInEm").isEmpty());

		acaoReservaRecebida(anfitriao, idReserva, "check-in")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("EM_ANDAMENTO"))
				.andExpect(jsonPath("$.checkInEm").isNotEmpty())
				.andExpect(jsonPath("$.checkOutEm").isEmpty());

		acaoReservaRecebida(anfitriao, idReserva, "check-out")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FINALIZADA"))
				.andExpect(jsonPath("$.checkInEm").isNotEmpty())
				.andExpect(jsonPath("$.checkOutEm").isNotEmpty());

		mockMvc.perform(get("/api/reservas/{id}", idReserva).cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FINALIZADA"))
				.andExpect(jsonPath("$.checkInEm").isNotEmpty())
				.andExpect(jsonPath("$.checkOutEm").isNotEmpty());

		entityManager.flush();
		assertEquals("FINALIZADA", jdbcTemplate.queryForObject(
				"SELECT status FROM tb_reservas WHERE id_reserva = ?",
				String.class,
				idReserva));
		assertEquals(1, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_reservas WHERE id_reserva = ? AND check_in_em IS NOT NULL AND check_out_em IS NOT NULL",
				Integer.class,
				idReserva));
	}

	@Test
	void deveRespeitarDataEOrdemDasTransicoesDaReserva() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 2, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate entrada = LocalDate.now().plusDays(2);
		MvcResult criacao = solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(2), idAnimal)
				.andExpect(status().isCreated())
				.andReturn();
		Long idReserva = idDaResposta(criacao);

		acaoReservaRecebida(anfitriao, idReserva, "check-in")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("confirmada")));
		acaoReservaRecebida(anfitriao, idReserva, "check-out")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("em andamento")));

		acaoReservaRecebida(anfitriao, idReserva, "confirmacao")
				.andExpect(status().isOk());
		acaoReservaRecebida(anfitriao, idReserva, "confirmacao")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("pendente")));
		acaoReservaRecebida(anfitriao, idReserva, "check-in")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("data de entrada")));
	}

	@Test
	void cancelamentoDevePreservarHistoricoELiberarCapacidade() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 1, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idNina = cadastrarAnimal(tutor, "Nina", 1L);
		Cookie outroTutor = cadastrarEAutenticarTutor("Bia", "bia@example.com");
		Long idMel = cadastrarAnimal(outroTutor, "Mel", 1L);
		LocalDate entrada = LocalDate.now().plusDays(2);
		MvcResult primeira = solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(2), idNina)
				.andExpect(status().isCreated())
				.andReturn();
		Long primeiraReserva = idDaResposta(primeira);

		mockMvc.perform(apoio.comCsrf(put("/api/reservas/{id}/cancelamento", primeiraReserva)
				.cookie(tutor)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELADA"));

		MvcResult segunda = solicitarReserva(outroTutor, idAnuncio, entrada, entrada.plusDays(2), idMel)
				.andExpect(status().isCreated())
				.andReturn();
		Long segundaReserva = idDaResposta(segunda);
		acaoReservaRecebida(anfitriao, segundaReserva, "confirmacao")
				.andExpect(status().isOk());
		acaoReservaRecebida(anfitriao, segundaReserva, "cancelamento")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELADA"));

		assertEquals(2, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_reservas WHERE id_reserva IN (?, ?)",
				Integer.class,
				primeiraReserva,
				segundaReserva));
	}

	@Test
	void deveIsolarReservasRecebidasPeloAnfitriaoProprietarioEPorPerfil() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 2, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate entrada = LocalDate.now().plusDays(1);
		MvcResult criacao = solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idAnimal)
				.andExpect(status().isCreated())
				.andReturn();
		Long idReserva = idDaResposta(criacao);
		Cookie outroAnfitriao = cadastrarEAutenticarAnfitriao(
				"Beto Responsável",
				"beto@example.com",
				"Casa do Beto");

		mockMvc.perform(get("/api/reservas-recebidas").cookie(outroAnfitriao))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(get("/api/reservas-recebidas/{id}", idReserva).cookie(outroAnfitriao))
				.andExpect(status().isNotFound());
		acaoReservaRecebida(outroAnfitriao, idReserva, "confirmacao")
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/reservas-recebidas").cookie(tutor))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/reservas-recebidas"))
				.andExpect(status().isUnauthorized());

		usuarioService.garantirAdministradorInicial("Administrador", "admin@pethotel.com", "senha-segura");
		Cookie administrador = apoio.autenticar("admin@pethotel.com");
		mockMvc.perform(get("/api/reservas-recebidas").cookie(administrador))
				.andExpect(status().isForbidden());
	}

	@Test
	void reservaEmAndamentoOuFinalizadaNaoDeveSerCanceladaNemReaberta() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao();
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina", 2, "95.50", List.of(1L));
		Cookie tutor = cadastrarEAutenticarTutor("Ryan", "ryan@example.com");
		Long idAnimal = cadastrarAnimal(tutor, "Nina", 1L);
		LocalDate entrada = LocalDate.now();
		MvcResult criacao = solicitarReserva(tutor, idAnuncio, entrada, entrada.plusDays(1), idAnimal)
				.andExpect(status().isCreated())
				.andReturn();
		Long idReserva = idDaResposta(criacao);

		acaoReservaRecebida(anfitriao, idReserva, "confirmacao").andExpect(status().isOk());
		acaoReservaRecebida(anfitriao, idReserva, "check-in").andExpect(status().isOk());
		mockMvc.perform(apoio.comCsrf(put("/api/reservas/{id}/cancelamento", idReserva)
				.cookie(tutor)))
				.andExpect(status().isConflict());
		acaoReservaRecebida(anfitriao, idReserva, "cancelamento")
				.andExpect(status().isConflict());
		acaoReservaRecebida(anfitriao, idReserva, "check-out")
				.andExpect(status().isOk());
		acaoReservaRecebida(anfitriao, idReserva, "check-out")
				.andExpect(status().isConflict());
		acaoReservaRecebida(anfitriao, idReserva, "confirmacao")
				.andExpect(status().isConflict());
	}

	private Cookie cadastrarEAutenticarAnfitriao() throws Exception {
		return cadastrarEAutenticarAnfitriao(
				"Ana Responsável",
				"ana@example.com",
				"Cantinho da Ana");
	}

	private Cookie cadastrarEAutenticarAnfitriao(
			String nome,
			String email,
			String nomePublico) throws Exception {
		anfitriaoService.cadastrar(
				nome,
				email,
				"senha-segura",
				nomePublico,
				TipoAnfitriao.PET_SITTER,
				"(21) 99999-9999",
				"Cuidado individual.");
		return apoio.autenticar(email);
	}

	private Cookie cadastrarEAutenticarTutor(String nome, String email) throws Exception {
		apoio.cadastrarTutor(nome, email);
		return apoio.autenticar(email);
	}

	private Long cadastrarAnimal(Cookie tutor, String nome, Long idEspecie) throws Exception {
		MvcResult resultado = mockMvc.perform(apoio.comCsrf(post("/api/animais")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "idEspecie": %d,
						  "nome": "%s"
						}
						""".formatted(idEspecie, nome))))
				.andExpect(status().isCreated())
				.andReturn();
		return idDoLocation(resultado);
	}

	private Long cadastrarAnuncio(
			Cookie anfitriao,
			String nome,
			int capacidade,
			String diaria,
			List<Long> idsEspecies) throws Exception {
		MvcResult resultado = mockMvc.perform(apoio.comCsrf(post("/api/anuncios")
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content(corpoAnuncio(nome, capacidade, diaria, idsEspecies))))
				.andExpect(status().isCreated())
				.andReturn();
		return idDoLocation(resultado);
	}

	private void atualizarValorDoAnuncio(Cookie anfitriao, Long idAnuncio, String diaria) throws Exception {
		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}", idAnuncio)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content(corpoAnuncio("Recanto da Nina", 3, diaria, List.of(1L, 2L)))))
				.andExpect(status().isOk());
	}

	private void alterarSituacaoAnuncio(
			Cookie anfitriao,
			Long idAnuncio,
			String operacao,
			boolean valor) throws Exception {
		String campo = operacao.equals("ativacao") ? "ativo" : "disponivel";
		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/{operacao}", idAnuncio, operacao)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"%s\":%s}".formatted(campo, valor))))
				.andExpect(status().isOk());
	}

	private void alterarAtivacaoAnimal(Cookie tutor, Long idAnimal, boolean ativo) throws Exception {
		mockMvc.perform(apoio.comCsrf(put("/api/animais/{id}/ativacao", idAnimal)
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":%s}".formatted(ativo))))
				.andExpect(status().isOk());
	}

	private org.springframework.test.web.servlet.ResultActions solicitarReserva(
			Cookie tutor,
			Long idAnuncio,
			LocalDate entrada,
			LocalDate saida,
			Long... idsAnimais) throws Exception {
		String ids = java.util.Arrays.stream(idsAnimais)
				.map(String::valueOf)
				.collect(java.util.stream.Collectors.joining(","));
		return mockMvc.perform(apoio.comCsrf(post("/api/reservas")
				.cookie(tutor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "idAnuncio": %d,
						  "dataEntrada": "%s",
						  "dataSaida": "%s",
						  "idsAnimais": [%s]
						}
						""".formatted(idAnuncio, entrada, saida, ids))));
	}

	private org.springframework.test.web.servlet.ResultActions acaoReservaRecebida(
			Cookie anfitriao,
			Long idReserva,
			String acao) throws Exception {
		return mockMvc.perform(apoio.comCsrf(put(
				"/api/reservas-recebidas/{id}/{acao}",
				idReserva,
				acao).cookie(anfitriao)));
	}

	private String corpoAnuncio(
			String nome,
			int capacidade,
			String diaria,
			List<Long> idsEspecies) {
		String ids = idsEspecies.stream()
				.map(String::valueOf)
				.collect(java.util.stream.Collectors.joining(","));
		return """
				{
				  "nome": "%s",
				  "descricao": "Cuidado individual em ambiente familiar.",
				  "tipoServico": "PET_SITTING",
				  "cidade": "Niterói",
				  "estado": "RJ",
				  "capacidadeMaxima": %d,
				  "valorDiaria": %s,
				  "idEspecies": [%s]
				}
				""".formatted(nome, capacidade, diaria, ids);
	}

	private Long idDoLocation(MvcResult resultado) {
		String location = resultado.getResponse().getHeader("Location");
		return Long.valueOf(location.substring(location.lastIndexOf('/') + 1));
	}

	private Long idDaResposta(MvcResult resultado) throws Exception {
		return ((Number) JsonPath.read(
				resultado.getResponse().getContentAsString(),
				"$.id")).longValue();
	}
}
