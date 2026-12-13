package br.edu.infnet.pethotel.seguranca;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pethotel.jwt")
public record JwtProperties(
		String segredo,
		String emissor,
		Duration duracao,
		String nomeCookie,
		boolean cookieSeguro) {

	public JwtProperties {
		if (segredo == null || segredo.isBlank()) {
			throw new IllegalArgumentException("PETHOTEL_JWT_SECRET deve ser informado em Base64.");
		}
		if (emissor == null || emissor.isBlank()) {
			throw new IllegalArgumentException("O emissor JWT deve ser informado.");
		}
		if (duracao == null || duracao.isNegative() || duracao.isZero()) {
			throw new IllegalArgumentException("A duração do JWT deve ser positiva.");
		}
		if (nomeCookie == null || nomeCookie.isBlank()) {
			throw new IllegalArgumentException("O nome do cookie JWT deve ser informado.");
		}
	}
}
