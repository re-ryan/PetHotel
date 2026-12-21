package br.edu.infnet.pethotel.configuracao;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RecuperacaoSenhaProperties.class)
public class RecuperacaoSenhaConfig {
}
