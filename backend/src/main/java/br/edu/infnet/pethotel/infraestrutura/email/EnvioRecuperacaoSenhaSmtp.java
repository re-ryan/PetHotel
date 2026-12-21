package br.edu.infnet.pethotel.infraestrutura.email;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import br.edu.infnet.pethotel.aplicacao.EnvioRecuperacaoSenha;
import br.edu.infnet.pethotel.configuracao.RecuperacaoSenhaProperties;

@Component
@ConditionalOnProperty(
		name = "pethotel.recuperacao-senha.email-habilitado",
		havingValue = "true")
public class EnvioRecuperacaoSenhaSmtp implements EnvioRecuperacaoSenha {

	private final JavaMailSender mailSender;
	private final RecuperacaoSenhaProperties properties;

	public EnvioRecuperacaoSenhaSmtp(
			JavaMailSender mailSender,
			RecuperacaoSenhaProperties properties) {
		this.mailSender = mailSender;
		this.properties = properties;
	}

	@Override
	public boolean estaDisponivel() {
		return true;
	}

	@Override
	public void enviar(String destinatario, String nome, String token) {
		String link = UriComponentsBuilder.fromUri(properties.urlFrontend())
				.fragment("recuperacao=" + token)
				.build()
				.encode()
				.toUriString();
		SimpleMailMessage mensagem = new SimpleMailMessage();
		mensagem.setFrom(properties.remetente());
		mensagem.setTo(destinatario);
		mensagem.setSubject("Redefinição de senha do PetHotel");
		mensagem.setText("""
				Olá, %s.

				Recebemos uma solicitação para redefinir sua senha no PetHotel.
				Use o link abaixo dentro de %d minutos:

				%s

				Se você não fez esta solicitação, ignore esta mensagem.
				""".formatted(nome, properties.duracao().toMinutes(), link));
		mailSender.send(mensagem);
	}
}
