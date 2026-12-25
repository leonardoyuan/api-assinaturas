package com.leonardoyuan.assinaturas.plano;

public class PlanoNaoEncontradoException extends RuntimeException {

	public PlanoNaoEncontradoException(Long planoId) {
		super("Plano %d não encontrado".formatted(planoId));
	}

}
