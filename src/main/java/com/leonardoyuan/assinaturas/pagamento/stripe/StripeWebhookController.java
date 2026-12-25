package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.leonardoyuan.assinaturas.pagamento.PagamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Webhook")
@RestController
@RequestMapping("/webhooks/stripe")
@RequiredArgsConstructor
public class StripeWebhookController {

	private final LeitorDeAvisos leitorDeAvisos;
	private final PagamentoService pagamentoService;

	/** O corpo chega como texto puro porque a assinatura digital vale para ele exatamente como foi enviado. */
	@Operation(summary = "Recebe os avisos do Stripe",
			description = "Só o Stripe consegue usar: avisos sem a assinatura digital dele são recusados. "
					+ "Se a resposta não for 200, ele manda o aviso de novo mais tarde.")
	@ApiResponse(responseCode = "200", description = "Aviso recebido")
	@ApiResponse(responseCode = "400", description = "O aviso não veio do Stripe",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "503", description = "Não deu para confirmar o pagamento agora",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping
	public void receber(@RequestBody String corpo,
			@RequestHeader(name = "Stripe-Signature", required = false) String assinaturaDigital) {
		leitorDeAvisos.lerSessaoId(corpo, assinaturaDigital).ifPresent(pagamentoService::confirmarPagamento);
	}

}
