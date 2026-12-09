package br.edu.infnet.pethotel.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StatusController.class)
class StatusControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void deveRetornarOContratoDeStatusDaAplicacao() throws Exception {
		mockMvc.perform(get("/api/status"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.aplicacao").value("PetHotel"))
				.andExpect(jsonPath("$.status").value("online"))
				.andExpect(jsonPath("$.mensagem").value("Backend conectado com sucesso."));
	}

}
