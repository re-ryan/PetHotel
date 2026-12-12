package br.edu.infnet.pethotel.configuracao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.edu.infnet.pethotel.aplicacao.UsuarioService;

@Configuration(proxyBeanMethods = false)
public class AdministradorInicialConfig {

	private static final Logger LOGGER = LoggerFactory.getLogger(AdministradorInicialConfig.class);

	@Bean
	ApplicationRunner garantirAdministradorInicial(
			UsuarioService usuarioService,
			@Value("${pethotel.admin-inicial.nome:Administrador}") String nome,
			@Value("${pethotel.admin-inicial.email:}") String email,
			@Value("${pethotel.admin-inicial.senha:}") String senha) {
		return argumentos -> {
			if (email.isBlank() && senha.isBlank()) {
				return;
			}
			if (email.isBlank() || senha.length() < 8) {
				throw new IllegalStateException(
						"Informe PETHOTEL_ADMIN_EMAIL e uma PETHOTEL_ADMIN_SENHA com ao menos 8 caracteres.");
			}

			usuarioService.garantirAdministradorInicial(nome, email, senha);
			LOGGER.info("Administrador inicial verificado para o e-mail configurado.");
		};
	}
}
