package com.leonardoyuan.assinaturas.pagamento;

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

@Tag(name = "Pagamento")
@RestController
@RequestMapping("/assinaturas/{assinaturaId}/pagamento")
@RequiredArgsConstructor
public class PagamentoController {

	private final PagamentoService pagamentoService;

	@Operation(summary = "Gera o link para pagar a assinatura",
			description = "Abra o link no navegador. Enquanto ele valer, pedir de novo devolve o mesmo.")
	@ApiResponse(responseCode = "200", description = "Link de pagamento")
	@ApiResponse(responseCode = "404", description = "Assinatura não encontrada",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "409", description = "A assinatura não está esperando pagamento",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "503", description = "Pagamento indisponível no momento",
			content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping
	public LinkDePagamentoResponse gerarLink(@PathVariable Long assinaturaId) {
		return new LinkDePagamentoResponse(pagamentoService.gerarLink(assinaturaId));
	}

}
