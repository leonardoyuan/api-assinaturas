package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.AssinaturaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Cancelamento")
@RestController
@RequestMapping("/assinaturas/{assinaturaId}/cancelamento")
@RequiredArgsConstructor
public class CancelamentoController {

	private final CancelamentoService cancelamentoService;

	@Operation(summary = "Cancela a assinatura",
			description = "Vale na hora, e o cartão não é mais cobrado. Cancelar de novo não muda nada.")
	@ApiResponse(responseCode = "200", description = "Assinatura cancelada")
	@ApiResponse(responseCode = "404", description = "Assinatura não encontrada",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "409", description = "A assinatura mudou durante o cancelamento",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "503", description = "Não deu para falar com o Stripe agora",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping
	public AssinaturaResponse cancelar(@PathVariable Long assinaturaId) {
		return AssinaturaResponse.de(cancelamentoService.cancelar(assinaturaId));
	}

}
