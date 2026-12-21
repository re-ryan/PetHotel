package br.edu.infnet.pethotel.configuracao;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pethotel.recuperacao-senha")
public record RecuperacaoSenhaProperties(
		Duration duracao,
		Duration intervaloSolicitacoes,
		URI urlFrontend,
		String remetente,
		boolean emailHabilitado) {

	public RecuperacaoSenhaProperties {
		if (duracao == null || duracao.isZero() || duracao.isNegative()) {
			throw new IllegalArgumentException("A duração da recuperação de senha deve ser positiva.");
		}
		if (intervaloSolicitacoes == null
				|| intervaloSolicitacoes.isZero()
				|| intervaloSolicitacoes.isNegative()) {
			throw new IllegalArgumentException("O intervalo entre recuperações deve ser positivo.");
		}
		if (urlFrontend == null
				|| !urlFrontend.isAbsolute()
				|| !("http".equalsIgnoreCase(urlFrontend.getScheme())
						|| "https".equalsIgnoreCase(urlFrontend.getScheme()))) {
			throw new IllegalArgumentException("A URL do frontend deve ser absoluta e usar HTTP ou HTTPS.");
		}
		if (emailHabilitado && (remetente == null || remetente.isBlank())) {
			throw new IllegalArgumentException(
					"O remetente da recuperação deve ser informado quando o envio estiver habilitado.");
		}
	}
}
