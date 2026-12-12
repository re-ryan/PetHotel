package br.edu.infnet.pethotel.api.especie;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EspecieControllerIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void deveListarEspeciesAtivasEmOrdemAlfabetica() throws Exception {
		mockMvc.perform(get("/api/especies"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").isNumber())
				.andExpect(jsonPath("$[0].nome").value("Cão"))
				.andExpect(jsonPath("$[1].id").isNumber())
				.andExpect(jsonPath("$[1].nome").value("Gato"))
				.andExpect(jsonPath("$[0].ativo").doesNotExist());
	}

	@Test
	void deveConsultarEspeciePorId() throws Exception {
		mockMvc.perform(get("/api/especies/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.nome").value("Cão"))
				.andExpect(jsonPath("$.ativo").doesNotExist());
	}

	@Test
	void deveRetornarNaoEncontradoParaEspecieInexistente() throws Exception {
		mockMvc.perform(get("/api/especies/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível encontrar a espécie com id 999999."));
	}
}
