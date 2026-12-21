package br.edu.infnet.pethotel.aplicacao;

public interface EnvioRecuperacaoSenha {

	boolean estaDisponivel();

	void enviar(String destinatario, String nome, String token);
}
