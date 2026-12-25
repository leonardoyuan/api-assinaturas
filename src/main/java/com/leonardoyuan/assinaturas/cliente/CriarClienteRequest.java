package com.leonardoyuan.assinaturas.cliente;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CriarClienteRequest(

		@Schema(example = "Maria Souza")
		@NotBlank(message = "é obrigatório")
		@Size(max = 120, message = "deve ter no máximo 120 caracteres")
		String nome,

		@Schema(example = "maria@exemplo.com")
		@NotBlank(message = "é obrigatório")
		@Email(message = "deve ser um e-mail válido")
		@Size(max = 254, message = "deve ter no máximo 254 caracteres")
		String email
) {
}
