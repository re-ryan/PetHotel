package br.edu.infnet.pethotel.configuracao;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;

import br.edu.infnet.pethotel.api.erro.RespostaSeguranca;
import br.edu.infnet.pethotel.seguranca.CookieBearerTokenResolver;
import br.edu.infnet.pethotel.seguranca.JwtProperties;
import br.edu.infnet.pethotel.seguranca.TokenJwtValidator;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SegurancaConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			RespostaSeguranca respostaSeguranca,
			CookieBearerTokenResolver tokenResolver,
			JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
		http
				.authorizeHttpRequests(autorizacao -> autorizacao
						.requestMatchers(HttpMethod.GET, "/api/status", "/api/autenticacao/csrf").permitAll()
						.requestMatchers(HttpMethod.POST,
								"/api/autenticacao/login",
								"/api/autenticacao/recuperacao-senha/solicitacoes",
								"/api/autenticacao/recuperacao-senha/redefinicoes",
								"/api/usuarios").permitAll()
						.anyRequest().authenticated())
				.csrf(csrf -> csrf.spa())
				.oauth2ResourceServer(oauth2 -> oauth2
						.bearerTokenResolver(tokenResolver)
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
						.authenticationEntryPoint((request, response, exception) ->
								respostaSeguranca.escrever(
										response,
										HttpStatus.UNAUTHORIZED,
										"Não autenticado",
										"Faça login para acessar este recurso."))
						.accessDeniedHandler((request, response, exception) ->
								respostaSeguranca.escrever(
										response,
										HttpStatus.FORBIDDEN,
										"Acesso negado",
										"Você não possui permissão para realizar esta operação.")))
				.exceptionHandling(excecoes -> excecoes
						.authenticationEntryPoint((request, response, exception) ->
								respostaSeguranca.escrever(
										response,
										HttpStatus.UNAUTHORIZED,
										"Não autenticado",
										"Faça login para acessar este recurso."))
						.accessDeniedHandler((request, response, exception) ->
								respostaSeguranca.escrever(
										response,
										HttpStatus.FORBIDDEN,
										"Acesso negado",
										"Você não possui permissão para realizar esta operação.")))
				.sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.requestCache(cache -> cache.disable())
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable);

		return http.build();
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	CsrfTokenRepository csrfTokenRepository() {
		CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		repository.setCookiePath("/");
		return repository;
	}

	@Bean
	SecretKey jwtSecretKey(JwtProperties properties) {
		byte[] segredo;
		try {
			segredo = Base64.getDecoder().decode(properties.segredo());
		} catch (IllegalArgumentException exception) {
			throw new IllegalStateException("PETHOTEL_JWT_SECRET deve conter Base64 válido.", exception);
		}

		if (segredo.length < 32) {
			throw new IllegalStateException("PETHOTEL_JWT_SECRET deve representar pelo menos 32 bytes.");
		}

		return new SecretKeySpec(segredo, "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey secretKey) {
		return NimbusJwtEncoder.withSecretKey(secretKey)
				.algorithm(MacAlgorithm.HS256)
				.build();
	}

	@Bean
	JwtDecoder jwtDecoder(
			SecretKey secretKey,
			JwtProperties properties,
			TokenJwtValidator tokenJwtValidator) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer(properties.emissor()),
				tokenJwtValidator));
		return decoder;
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
		authoritiesConverter.setAuthoritiesClaimName("perfil");
		authoritiesConverter.setAuthorityPrefix("ROLE_");

		JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
		authenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
		return authenticationConverter;
	}
}
