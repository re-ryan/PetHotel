package br.edu.infnet.pethotel.infraestrutura.email;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.net.URI;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import br.edu.infnet.pethotel.configuracao.RecuperacaoSenhaProperties;

class EnvioRecuperacaoSenhaSmtpTests {

	@Test
	void deveEnviarTokenNoFragmentoSemExpoLoNaRequisicaoHttp() {
		JavaMailSender mailSender = mock(JavaMailSender.class);
		RecuperacaoSenhaProperties properties = new RecuperacaoSenhaProperties(
				Duration.ofMinutes(30),
				Duration.ofMinutes(1),
				URI.create("https://pethotel.example.com/"),
				"contato@pethotel.example.com",
				true);
		EnvioRecuperacaoSenhaSmtp envio = new EnvioRecuperacaoSenhaSmtp(mailSender, properties);

		envio.enviar("tutor@example.com", "Tutor", "token-seguro");

		ArgumentCaptor<SimpleMailMessage> mensagem = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(mensagem.capture());
		assertArrayEquals(new String[] {"tutor@example.com"}, mensagem.getValue().getTo());
		String texto = mensagem.getValue().getText();
		assertNotNull(texto);
		assertTrue(texto.contains("https://pethotel.example.com/#recuperacao=token-seguro"));
		assertFalse(texto.contains("?recuperacao="));
	}
}
