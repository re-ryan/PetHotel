package br.edu.infnet.pethotel.api.erro;

import java.io.IOException;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

@Component
public class RespostaSeguranca {

	private final ObjectMapper objectMapper;

	public RespostaSeguranca(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public void escrever(
			HttpServletResponse response,
			HttpStatus status,
			String erro,
			String mensagem) throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		objectMapper.writeValue(
				response.getOutputStream(),
				new ErroResponse(status.value(), erro, mensagem, Map.of()));
	}

	public void escrever(HttpServletResponse response, Object corpo) throws IOException {
		response.setStatus(HttpStatus.OK.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		objectMapper.writeValue(response.getOutputStream(), corpo);
	}
}
