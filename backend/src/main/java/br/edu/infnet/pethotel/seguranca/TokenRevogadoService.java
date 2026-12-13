package br.edu.infnet.pethotel.seguranca;

import java.time.Instant;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.modelo.TokenRevogado;
import br.edu.infnet.pethotel.repositorio.TokenRevogadoRepository;

@Service
public class TokenRevogadoService {

	private final TokenRevogadoRepository tokenRevogadoRepository;

	public TokenRevogadoService(TokenRevogadoRepository tokenRevogadoRepository) {
		this.tokenRevogadoRepository = tokenRevogadoRepository;
	}

	@Transactional(readOnly = true)
	public boolean estaRevogado(String identificadorToken) {
		return tokenRevogadoRepository.existsByIdentificadorToken(identificadorToken);
	}

	@Transactional
	public void revogar(Jwt jwt) {
		String identificadorToken = jwt.getId();
		Instant expiraEm = jwt.getExpiresAt();
		Long idUsuario = Long.valueOf(jwt.getSubject());

		if (identificadorToken == null || expiraEm == null || !expiraEm.isAfter(Instant.now())) {
			return;
		}

		if (!tokenRevogadoRepository.existsByIdentificadorToken(identificadorToken)) {
			tokenRevogadoRepository.save(new TokenRevogado(
					idUsuario,
					identificadorToken,
					Instant.now(),
					expiraEm));
		}
	}

	@Transactional
	public long removerExpirados() {
		return tokenRevogadoRepository.deleteByExpiraEmLessThanEqual(Instant.now());
	}
}
