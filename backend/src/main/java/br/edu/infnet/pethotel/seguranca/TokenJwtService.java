package br.edu.infnet.pethotel.seguranca;

import java.time.Instant;
import java.util.UUID;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenJwtService {

	private final JwtEncoder jwtEncoder;
	private final JwtProperties jwtProperties;

	public TokenJwtService(JwtEncoder jwtEncoder, JwtProperties jwtProperties) {
		this.jwtEncoder = jwtEncoder;
		this.jwtProperties = jwtProperties;
	}

	public String emitir(DetalhesUsuario usuario) {
		Instant emitidoEm = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(jwtProperties.emissor())
				.subject(usuario.id().toString())
				.issuedAt(emitidoEm)
				.notBefore(emitidoEm)
				.expiresAt(emitidoEm.plus(jwtProperties.duracao()))
				.id(UUID.randomUUID().toString())
				.claim("perfil", usuario.perfil().name())
				.claim("versaoAutenticacao", usuario.versaoAutenticacao())
				.build();
		JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();

		return jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
	}
}
