package com.leonardoyuan.assinaturas.erro;

import com.leonardoyuan.assinaturas.assinatura.AssinaturaAbertaException;
import com.leonardoyuan.assinaturas.assinatura.AssinaturaNaoEncontradaException;
import com.leonardoyuan.assinaturas.cliente.ClienteNaoEncontradoException;
import com.leonardoyuan.assinaturas.cliente.EmailJaCadastradoException;
import com.leonardoyuan.assinaturas.pagamento.PagamentoException;
import com.leonardoyuan.assinaturas.pagamento.PagamentoNaoPermitidoException;
import com.leonardoyuan.assinaturas.pagamento.stripe.AvisoInvalidoException;
import com.leonardoyuan.assinaturas.plano.PlanoNaoEncontradoException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;
import java.util.TreeMap;

/** Transforma exceções em respostas de erro no formato Problem Details (RFC 9457). */
@Slf4j
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

	@ExceptionHandler({PlanoNaoEncontradoException.class, ClienteNaoEncontradoException.class,
			AssinaturaNaoEncontradaException.class})
	ProblemDetail naoEncontrado(RuntimeException ex) {
		return problema(HttpStatus.NOT_FOUND, "Recurso não encontrado", ex.getMessage());
	}

	@ExceptionHandler({EmailJaCadastradoException.class, AssinaturaAbertaException.class,
			PagamentoNaoPermitidoException.class})
	ProblemDetail conflito(RuntimeException ex) {
		return problema(HttpStatus.CONFLICT, "Operação não permitida", ex.getMessage());
	}

	@ExceptionHandler(AvisoInvalidoException.class)
	ProblemDetail avisoInvalido(AvisoInvalidoException ex) {
		log.warn("Webhook: {}", ex.getMessage());
		return problema(HttpStatus.BAD_REQUEST, "Aviso inválido", "O aviso não veio do Stripe");
	}

	@ExceptionHandler(PagamentoException.class)
	ProblemDetail falhaNoPagamento(PagamentoException ex) {
		log.warn("Pagamento falhou: {}", ex.getMessage(), ex.getCause());
		return problema(HttpStatus.SERVICE_UNAVAILABLE, "Pagamento indisponível",
				"Não foi possível falar com o Stripe agora. A assinatura continua salva, tente de novo mais tarde.");
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
			MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

		Map<String, String> erros = new TreeMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(erro -> erros.putIfAbsent(erro.getField(), erro.getDefaultMessage()));

		ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
				"Um ou mais campos estão inválidos");
		problema.setProperty("erros", erros);
		return ResponseEntity.badRequest().body(problema);
	}

	private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
		problema.setTitle(titulo);
		return problema;
	}

}
