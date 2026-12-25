package com.leonardoyuan.assinaturas.plano;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CriarPlanoRequest(

		@Schema(example = "Mensal")
		@NotBlank(message = "é obrigatório")
		@Size(max = 120, message = "deve ter no máximo 120 caracteres")
		String nome,

		@Schema(example = "29.90", description = "Preço por mês, em reais")
		@NotNull(message = "é obrigatório")
		@Positive(message = "deve ser maior que zero")
		@Digits(integer = 8, fraction = 2, message = "deve ter no máximo 8 dígitos e 2 casas decimais")
		BigDecimal preco
) {
}
