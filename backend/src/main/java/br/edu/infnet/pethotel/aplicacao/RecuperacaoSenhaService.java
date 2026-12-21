package br.edu.infnet.pethotel.aplicacao;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.aplicacao.excecao.TokenRecuperacaoSenhaInvalidoException;
import br.edu.infnet.pethotel.configuracao.RecuperacaoSenhaProperties;
import br.edu.infnet.pethotel.modelo.RecuperacaoSenha;
import br.edu.infnet.pethotel.modelo.Usuario;
import br.edu.infnet.pethotel.repositorio.RecuperacaoSenhaRepository;
import br.edu.infnet.pethotel.repositorio.UsuarioRepository;

@Service
public class RecuperacaoSenhaService {

	private static final Logger LOGGER = LoggerFactory.getLogger(RecuperacaoSenhaService.class);
	private static final int TAMANHO_TOKEN_BYTES = 32;
	private static final Duration RETENCAO_APOS_EXPIRACAO = Duration.ofDays(1);

	private final UsuarioRepository usuarioRepository;
	private final RecuperacaoSenhaRepository recuperacaoRepository;
	private final PasswordEncoder passwordEncoder;
	private final EnvioRecuperacaoSenha envioRecuperacaoSenha;
	private final RecuperacaoSenhaProperties properties;
	private final SecureRandom secureRandom = new SecureRandom();

	public RecuperacaoSenhaService(
			UsuarioRepository usuarioRepository,
			RecuperacaoSenhaRepository recuperacaoRepository,
			PasswordEncoder passwordEncoder,
			EnvioRecuperacaoSenha envioRecuperacaoSenha,
			RecuperacaoSenhaProperties properties) {
		this.usuarioRepository = usuarioRepository;
		this.recuperacaoRepository = recuperacaoRepository;
		this.passwordEncoder = passwordEncoder;
		this.envioRecuperacaoSenha = envioRecuperacaoSenha;
		this.properties = properties;
	}

	@Transactional
	public void solicitar(String email) {
		if (!envioRecuperacaoSenha.estaDisponivel()) {
			return;
		}

		Instant agora = Instant.now();
		recuperacaoRepository.deleteByExpiraEmBefore(agora.minus(RETENCAO_APOS_EXPIRACAO));
		String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
		Usuario usuario = usuarioRepository.buscarAtivoPorEmailParaAtualizar(emailNormalizado)
				.orElse(null);
		if (usuario == null
				|| recuperacaoRepository.existsByUsuarioIdAndCriadoEmAfter(
						usuario.getId(), agora.minus(properties.intervaloSolicitacoes()))) {
			return;
		}

		recuperacaoRepository.marcarPendentesComoUsadas(usuario.getId(), agora);
		String token = gerarToken();
		RecuperacaoSenha recuperacao = recuperacaoRepository.saveAndFlush(new RecuperacaoSenha(
				usuario,
				hash(token),
				agora,
				agora.plus(properties.duracao())));

		try {
			envioRecuperacaoSenha.enviar(usuario.getEmail(), usuario.getNome(), token);
		} catch (RuntimeException exception) {
			recuperacao.marcarComoUsada(Instant.now());
			recuperacaoRepository.saveAndFlush(recuperacao);
			LOGGER.warn("Não foi possível entregar uma solicitação de recuperação de senha.");
		}
	}

	@Transactional
	public void redefinir(String token, String novaSenha) {
		Instant agora = Instant.now();
		RecuperacaoSenha recuperacao = recuperacaoRepository
				.buscarPorTokenHashParaAtualizar(hash(token))
				.orElseThrow(TokenRecuperacaoSenhaInvalidoException::new);
		if (!recuperacao.podeSerUsadaEm(agora)) {
			throw new TokenRecuperacaoSenhaInvalidoException();
		}

		Usuario usuario = recuperacao.getUsuario();
		usuario.redefinirSenha(passwordEncoder.encode(novaSenha));
		usuarioRepository.saveAndFlush(usuario);
		recuperacaoRepository.marcarPendentesComoUsadas(usuario.getId(), agora);
	}

	private String gerarToken() {
		byte[] bytes = new byte[TAMANHO_TOKEN_BYTES];
		secureRandom.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String hash(String token) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 não está disponível.", exception);
		}
	}
}
