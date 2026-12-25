package com.leonardoyuan.assinaturas.assinatura;

public class AssinaturaNaoEncontradaException extends RuntimeException {

	public AssinaturaNaoEncontradaException(Long assinaturaId) {
		super("Assinatura %d não encontrada".formatted(assinaturaId));
	}

}
