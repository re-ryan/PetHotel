package br.edu.infnet.pethotel.seguranca;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.modelo.Usuario;
import br.edu.infnet.pethotel.repositorio.UsuarioRepository;

/**
 * Complementa a validação criptográfica do JWT com o estado atual da conta.
 * Assim, inativação, mudança de perfil, redefinição de senha e logout invalidam
 * tokens ainda não expirados.
 */
@Component
public class TokenJwtValidator implements OAuth2TokenValidator<Jwt> {

	private static final OAuth2Error TOKEN_INVALIDO = new OAuth2Error(
			"invalid_token",
			"O token não representa um usuário ativo ou foi revogado.",
			null);

	private final UsuarioRepository usuarioRepository;
	private final TokenRevogadoService tokenRevogadoService;

	public TokenJwtValidator(
			UsuarioRepository usuarioRepository,
			TokenRevogadoService tokenRevogadoService) {
		this.usuarioRepository = usuarioRepository;
		this.tokenRevogadoService = tokenRevogadoService;
	}

	@Override
	public OAuth2TokenValidatorResult validate(Jwt jwt) {
		try {
			Long idUsuario = Long.valueOf(jwt.getSubject());
			PerfilUsuario perfil = PerfilUsuario.valueOf(jwt.getClaimAsString("perfil"));
			String identificadorToken = jwt.getId();
			Number versaoAutenticacao = jwt.getClaim("versaoAutenticacao");
			Usuario usuario = usuarioRepository.findByIdAndAtivoTrue(idUsuario).orElse(null);

			if (identificadorToken == null
					|| versaoAutenticacao == null
					|| tokenRevogadoService.estaRevogado(identificadorToken)
					|| usuario == null
					|| usuario.getPerfil() != perfil
					|| usuario.getVersaoAutenticacao() != versaoAutenticacao.longValue()) {
				return OAuth2TokenValidatorResult.failure(TOKEN_INVALIDO);
			}

			return OAuth2TokenValidatorResult.success();
		} catch (IllegalArgumentException | NullPointerException exception) {
			return OAuth2TokenValidatorResult.failure(TOKEN_INVALIDO);
		}
	}
}
