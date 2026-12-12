package br.edu.infnet.pethotel.configuracao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

import br.edu.infnet.pethotel.api.autenticacao.SessaoResponse;
import br.edu.infnet.pethotel.api.erro.RespostaSeguranca;
import br.edu.infnet.pethotel.seguranca.UsuarioAutenticado;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SegurancaConfig {

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			RespostaSeguranca respostaSeguranca) throws Exception {
		HttpSessionCsrfTokenRepository csrfTokenRepository = new HttpSessionCsrfTokenRepository();

		http
				.authorizeHttpRequests(autorizacao -> autorizacao
						.requestMatchers(HttpMethod.GET, "/api/status", "/api/autenticacao/csrf").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/autenticacao/login", "/api/usuarios").permitAll()
						.anyRequest().authenticated())
				.csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository))
				.formLogin(formulario -> formulario
						.loginProcessingUrl("/api/autenticacao/login")
						.successHandler((request, response, authentication) ->
								respostaSeguranca.escrever(
										response,
										SessaoResponse.de(obterUsuario(authentication))))
						.failureHandler((request, response, exception) ->
								respostaSeguranca.escrever(
										response,
										HttpStatus.UNAUTHORIZED,
										"Não autenticado",
										"E-mail ou senha inválidos.")))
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
				.requestCache(cache -> cache.disable())
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.sessionManagement(Customizer.withDefaults());

		return http.build();
	}

	private UsuarioAutenticado obterUsuario(Authentication authentication) {
		return (UsuarioAutenticado) authentication.getPrincipal();
	}
}
