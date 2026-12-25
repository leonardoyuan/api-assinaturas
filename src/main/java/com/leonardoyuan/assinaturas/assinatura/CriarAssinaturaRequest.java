package com.leonardoyuan.assinaturas.assinatura;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CriarAssinaturaRequest(

		@Schema(example = "1")
		@NotNull(message = "é obrigatório")
		Long clienteId,

		@Schema(example = "1")
		@NotNull(message = "é obrigatório")
		Long planoId
) {
}
