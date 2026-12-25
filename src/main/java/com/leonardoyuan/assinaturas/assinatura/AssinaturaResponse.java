package com.leonardoyuan.assinaturas.assinatura;

import java.time.Instant;

public record AssinaturaResponse(
		Long id,
		Long clienteId,
		Long planoId,
		StatusAssinatura status,
		Instant criadoEm
) {

	public static AssinaturaResponse de(Assinatura assinatura) {
		return new AssinaturaResponse(
				assinatura.getId(),
				assinatura.getClienteId(),
				assinatura.getPlanoId(),
				assinatura.getStatus(),
				assinatura.getCriadoEm());
	}

}
