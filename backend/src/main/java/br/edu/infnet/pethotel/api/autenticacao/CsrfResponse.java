package br.edu.infnet.pethotel.api.autenticacao;

public record CsrfResponse(String token, String nomeCabecalho) {
}
