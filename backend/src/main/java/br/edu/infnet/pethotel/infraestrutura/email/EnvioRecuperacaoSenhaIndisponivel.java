package br.edu.infnet.pethotel.infraestrutura.email;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import br.edu.infnet.pethotel.aplicacao.EnvioRecuperacaoSenha;

@Component
@ConditionalOnProperty(
		name = "pethotel.recuperacao-senha.email-habilitado",
		havingValue = "false",
		matchIfMissing = true)
public class EnvioRecuperacaoSenhaIndisponivel implements EnvioRecuperacaoSenha {

	@Override
	public boolean estaDisponivel() {
		return false;
	}

	@Override
	public void enviar(String destinatario, String nome, String token) {
		throw new IllegalStateException("O envio de recuperação de senha não está configurado.");
	}
}
