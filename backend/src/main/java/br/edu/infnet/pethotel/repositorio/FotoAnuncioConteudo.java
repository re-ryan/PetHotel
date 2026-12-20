package br.edu.infnet.pethotel.repositorio;

public record FotoAnuncioConteudo(
		byte[] dados,
		String tipoConteudo,
		String nomeOriginal) {

	public FotoAnuncioConteudo {
		dados = dados.clone();
	}

	@Override
	public byte[] dados() {
		return dados.clone();
	}
}
