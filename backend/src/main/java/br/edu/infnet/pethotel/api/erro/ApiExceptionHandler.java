package br.edu.infnet.pethotel.api.erro;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import br.edu.infnet.pethotel.aplicacao.excecao.CredenciaisInvalidasException;
import br.edu.infnet.pethotel.aplicacao.excecao.DisponibilidadeReservaException;
import br.edu.infnet.pethotel.aplicacao.excecao.EmailJaCadastradoException;
import br.edu.infnet.pethotel.aplicacao.excecao.ImagemAnuncioInvalidaException;
import br.edu.infnet.pethotel.aplicacao.excecao.LimiteFotosAnuncioException;
import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.aplicacao.excecao.SolicitacaoReservaInvalidaException;
import br.edu.infnet.pethotel.aplicacao.excecao.SituacaoReservaInvalidaException;
import br.edu.infnet.pethotel.aplicacao.excecao.TokenRecuperacaoSenhaInvalidoException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErroResponse> tratarValidacao(MethodArgumentNotValidException exception) {
		Map<String, String> campos = new LinkedHashMap<>();
		exception.getBindingResult().getFieldErrors().forEach(erro ->
				campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));

		return resposta(
				HttpStatus.BAD_REQUEST,
				"Dados inválidos",
				"Revise os campos informados.",
				campos);
	}

	@ExceptionHandler(EmailJaCadastradoException.class)
	public ResponseEntity<ErroResponse> tratarEmailJaCadastrado(EmailJaCadastradoException exception) {
		return resposta(HttpStatus.CONFLICT, "E-mail já cadastrado", exception.getMessage(), Map.of());
	}

	@ExceptionHandler(CredenciaisInvalidasException.class)
	public ResponseEntity<ErroResponse> tratarCredenciaisInvalidas(CredenciaisInvalidasException exception) {
		return resposta(HttpStatus.UNAUTHORIZED, "Não autenticado", exception.getMessage(), Map.of());
	}

	@ExceptionHandler(RecursoNaoEncontradoException.class)
	public ResponseEntity<ErroResponse> tratarRecursoNaoEncontrado(RecursoNaoEncontradoException exception) {
		return resposta(HttpStatus.NOT_FOUND, "Recurso não encontrado", exception.getMessage(), Map.of());
	}

	@ExceptionHandler(ImagemAnuncioInvalidaException.class)
	public ResponseEntity<ErroResponse> tratarImagemInvalida(ImagemAnuncioInvalidaException exception) {
		return resposta(HttpStatus.BAD_REQUEST, "Fotografia inválida", exception.getMessage(), Map.of());
	}

	@ExceptionHandler(LimiteFotosAnuncioException.class)
	public ResponseEntity<ErroResponse> tratarLimiteFotos(LimiteFotosAnuncioException exception) {
		return resposta(HttpStatus.CONFLICT, "Limite de fotografias", exception.getMessage(), Map.of());
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ErroResponse> tratarArquivoMuitoGrande(MaxUploadSizeExceededException exception) {
		return resposta(
				HttpStatus.CONTENT_TOO_LARGE,
				"Fotografia muito grande",
				"A fotografia deve possuir no máximo 1 MB.",
				Map.of());
	}

	@ExceptionHandler(SolicitacaoReservaInvalidaException.class)
	public ResponseEntity<ErroResponse> tratarSolicitacaoReservaInvalida(
			SolicitacaoReservaInvalidaException exception) {
		return resposta(
				HttpStatus.BAD_REQUEST,
				"Solicitação de reserva inválida",
				exception.getMessage(),
				Map.of());
	}

	@ExceptionHandler(DisponibilidadeReservaException.class)
	public ResponseEntity<ErroResponse> tratarDisponibilidadeReserva(
			DisponibilidadeReservaException exception) {
		return resposta(
				HttpStatus.CONFLICT,
				"Período indisponível",
				exception.getMessage(),
				Map.of());
	}

	@ExceptionHandler(SituacaoReservaInvalidaException.class)
	public ResponseEntity<ErroResponse> tratarSituacaoReservaInvalida(
			SituacaoReservaInvalidaException exception) {
		return resposta(
				HttpStatus.CONFLICT,
				"Situação da reserva inválida",
				exception.getMessage(),
				Map.of());
	}

	@ExceptionHandler(TokenRecuperacaoSenhaInvalidoException.class)
	public ResponseEntity<ErroResponse> tratarTokenRecuperacaoInvalido(
			TokenRecuperacaoSenhaInvalidoException exception) {
		return resposta(
				HttpStatus.BAD_REQUEST,
				"Recuperação de senha inválida",
				exception.getMessage(),
				Map.of());
	}

	private ResponseEntity<ErroResponse> resposta(
			HttpStatus status,
			String erro,
			String mensagem,
			Map<String, String> campos) {
		return ResponseEntity.status(status)
				.body(new ErroResponse(status.value(), erro, mensagem, campos));
	}
}
