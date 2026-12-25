package com.leonardoyuan.assinaturas.pagamento;

import io.swagger.v3.oas.annotations.media.Schema;

public record LinkDePagamentoResponse(

		@Schema(description = "Página do Stripe onde o cliente digita o cartão")
		String url
) {
}
