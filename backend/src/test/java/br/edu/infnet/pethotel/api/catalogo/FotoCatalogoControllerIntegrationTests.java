package br.edu.infnet.pethotel.api.catalogo;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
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
class FotoCatalogoControllerIntegrationTests {

	private static final byte[] PNG_VALIDO = criarPngValido();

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
	void anfitriaoDeveAdicionarConsultarListarEExcluirFotoDoProprioAnuncio() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina");

		MvcResult upload = enviarFoto(anfitriao, idAnuncio, "Quintal cercado", PNG_VALIDO)
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern(".*/api/anuncios/\\d+/fotos/\\d+/conteudo")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.descricaoAlternativa").value("Quintal cercado"))
				.andExpect(jsonPath("$.ordem").value(1))
				.andExpect(jsonPath("$.urlConteudo", matchesPattern("/api/anuncios/\\d+/fotos/\\d+/conteudo")))
				.andReturn();
		Long idFoto = ((Number) JsonPath.read(upload.getResponse().getContentAsString(), "$.id")).longValue();
		entityManager.flush();

		Integer tamanho = jdbcTemplate.queryForObject(
				"SELECT tamanho_bytes FROM tb_anuncio_fotos WHERE id_foto = ?",
				Integer.class,
				idFoto);
		String tipo = jdbcTemplate.queryForObject(
				"SELECT tipo_conteudo FROM tb_anuncio_fotos WHERE id_foto = ?",
				String.class,
				idFoto);
		assertTrue(tamanho > 0 && tamanho <= 1024 * 1024);
		assertEquals("image/png", tipo);

		mockMvc.perform(get("/api/anuncios").cookie(anfitriao))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].fotos.length()").value(1))
				.andExpect(jsonPath("$[0].fotos[0].id").value(idFoto));

		mockMvc.perform(get("/api/anuncios/{idAnuncio}/fotos/{idFoto}/conteudo", idAnuncio, idFoto)
				.cookie(anfitriao))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_PNG))
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("inline")));

		mockMvc.perform(apoio.comCsrf(delete("/api/anuncios/{idAnuncio}/fotos/{idFoto}", idAnuncio, idFoto)
				.cookie(anfitriao)))
				.andExpect(status().isNoContent());
		entityManager.flush();
		assertEquals(0, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_anuncio_fotos WHERE id_foto = ?",
				Integer.class,
				idFoto));

		enviarFoto(anfitriao, idAnuncio, "Nova fotografia", PNG_VALIDO)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.ordem").value(1));
	}

	@Test
	void deveRejeitarArquivoInvalidoTamanhoDescricaoELimiteDeCincoFotos() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina");

		enviarFoto(anfitriao, idAnuncio, "Arquivo inválido", "não é imagem".getBytes())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erro").value("Fotografia inválida"));

		byte[] muitoGrande = new byte[1024 * 1024 + 1];
		enviarFoto(anfitriao, idAnuncio, "Arquivo grande", muitoGrande)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("A fotografia deve possuir no máximo 1 MB."));

		enviarFoto(anfitriao, idAnuncio, "x".repeat(161), PNG_VALIDO)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem", containsString("160 caracteres")));

		for (int indice = 1; indice <= 5; indice++) {
			enviarFoto(anfitriao, idAnuncio, "Foto " + indice, PNG_VALIDO)
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.ordem").value(indice));
		}
		enviarFoto(anfitriao, idAnuncio, "Foto excedente", PNG_VALIDO)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.mensagem", containsString("no máximo cinco")));
	}

	@Test
	void anfitriaoNaoDeveAcessarOuAlterarFotosDeOutroAnfitriao() throws Exception {
		Cookie ana = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Cookie bia = cadastrarEAutenticarAnfitriao("bia@example.com", "Casa da Bia");
		Long idAnuncioBia = cadastrarAnuncio(bia, "Espaço da Bia");
		MvcResult upload = enviarFoto(bia, idAnuncioBia, "Sala", PNG_VALIDO)
				.andExpect(status().isCreated())
				.andReturn();
		Long idFoto = ((Number) JsonPath.read(upload.getResponse().getContentAsString(), "$.id")).longValue();

		mockMvc.perform(get("/api/anuncios/{idAnuncio}/fotos/{idFoto}/conteudo", idAnuncioBia, idFoto)
				.cookie(ana))
				.andExpect(status().isNotFound());

		mockMvc.perform(apoio.comCsrf(delete("/api/anuncios/{idAnuncio}/fotos/{idFoto}", idAnuncioBia, idFoto)
				.cookie(ana)))
				.andExpect(status().isNotFound());

		enviarFoto(ana, idAnuncioBia, "Tentativa", PNG_VALIDO)
				.andExpect(status().isNotFound());
	}

	@Test
	void tutorDeveConsultarCatalogoAutenticadoComAnunciosAtivosEFotografias() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Long idAtivo = cadastrarAnuncio(anfitriao, "Recanto da Nina");
		Long idInativo = cadastrarAnuncio(anfitriao, "Anúncio arquivado");
		MvcResult upload = enviarFoto(anfitriao, idAtivo, "Quintal cercado", PNG_VALIDO)
				.andExpect(status().isCreated())
				.andReturn();
		Long idFoto = ((Number) JsonPath.read(upload.getResponse().getContentAsString(), "$.id")).longValue();

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/ativacao", idInativo)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":false}")))
				.andExpect(status().isOk());

		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie tutor = apoio.autenticar("ryan@example.com");

		mockMvc.perform(get("/api/catalogo/anuncios").cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(idAtivo))
				.andExpect(jsonPath("$[0].nomeAnfitriao").value("Cantinho da Ana"))
				.andExpect(jsonPath("$[0].fotos[0].urlConteudo").value("/api/catalogo/fotos/" + idFoto))
				.andExpect(jsonPath("$[0].idAnfitriao").doesNotExist())
				.andExpect(jsonPath("$[0].email").doesNotExist())
				.andExpect(jsonPath("$[0].telefone").doesNotExist());

		mockMvc.perform(get("/api/catalogo/anuncios/{id}", idAtivo).cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Recanto da Nina"));

		mockMvc.perform(get("/api/catalogo/fotos/{idFoto}", idFoto).cookie(tutor))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_PNG));

		mockMvc.perform(get("/api/catalogo/anuncios/{id}", idInativo).cookie(tutor))
				.andExpect(status().isNotFound());
	}

	@Test
	void catalogoDeveSerExclusivoDoTutorEEsconderFotoDeAnuncioInativo() throws Exception {
		Cookie anfitriao = cadastrarEAutenticarAnfitriao("ana@example.com", "Cantinho da Ana");
		Long idAnuncio = cadastrarAnuncio(anfitriao, "Recanto da Nina");
		MvcResult upload = enviarFoto(anfitriao, idAnuncio, "Quintal", PNG_VALIDO)
				.andExpect(status().isCreated())
				.andReturn();
		Long idFoto = ((Number) JsonPath.read(upload.getResponse().getContentAsString(), "$.id")).longValue();
		apoio.cadastrarTutor("Ryan", "ryan@example.com");
		Cookie tutor = apoio.autenticar("ryan@example.com");

		mockMvc.perform(get("/api/catalogo/anuncios"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/catalogo/anuncios").cookie(anfitriao))
				.andExpect(status().isForbidden());

		usuarioService.garantirAdministradorInicial("Administrador", "admin@pethotel.com", "senha-segura");
		Cookie administrador = apoio.autenticar("admin@pethotel.com");
		mockMvc.perform(get("/api/catalogo/anuncios").cookie(administrador))
				.andExpect(status().isForbidden());

		mockMvc.perform(apoio.comCsrf(put("/api/anuncios/{id}/ativacao", idAnuncio)
				.cookie(anfitriao)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ativo\":false}")))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/catalogo/fotos/{idFoto}", idFoto).cookie(tutor))
				.andExpect(status().isNotFound());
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
				.content("""
						{
						  "nome": "%s",
						  "descricao": "Cuidado individual em ambiente familiar.",
						  "tipoServico": "PET_SITTING",
						  "cidade": "Niterói",
						  "estado": "RJ",
						  "capacidadeMaxima": 3,
						  "valorDiaria": 95.50,
						  "idEspecies": [1, 2]
						}
						""".formatted(nome))))
				.andExpect(status().isCreated())
				.andReturn();
		String localizacao = resultado.getResponse().getHeader("Location");
		return Long.valueOf(localizacao.substring(localizacao.lastIndexOf('/') + 1));
	}

	private org.springframework.test.web.servlet.ResultActions enviarFoto(
			Cookie anfitriao,
			Long idAnuncio,
			String descricao,
			byte[] dados) throws Exception {
		MockMultipartFile arquivo = new MockMultipartFile(
				"arquivo",
				"quintal.png",
				"image/png",
				dados);
		return mockMvc.perform(apoio.comCsrf(multipart("/api/anuncios/{idAnuncio}/fotos", idAnuncio)
				.file(arquivo)
				.param("descricaoAlternativa", descricao)
				.cookie(anfitriao)));
	}

	private static byte[] criarPngValido() {
		BufferedImage imagem = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
		imagem.setRGB(0, 0, 0x4A7C59);
		imagem.setRGB(1, 0, 0xF4A261);
		imagem.setRGB(0, 1, 0xFDF8F2);
		imagem.setRGB(1, 1, 0x264653);
		try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
			ImageIO.write(imagem, "png", saida);
			return saida.toByteArray();
		} catch (IOException exception) {
			throw new IllegalStateException("Não foi possível criar a imagem de teste.", exception);
		}
	}
}
