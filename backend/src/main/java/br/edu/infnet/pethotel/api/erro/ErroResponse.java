package br.edu.infnet.pethotel.api.erro;

import java.util.Map;

public record ErroResponse(
		int status,
		String erro,
		String mensagem,
		Map<String, String> campos) {
}
