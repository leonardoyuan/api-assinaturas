package com.leonardoyuan.assinaturas.cliente;

import java.time.Instant;

public record ClienteResponse(Long id, String nome, String email, Instant criadoEm) {

	public static ClienteResponse de(Cliente cliente) {
		return new ClienteResponse(cliente.getId(), cliente.getNome(), cliente.getEmail(), cliente.getCriadoEm());
	}

}
