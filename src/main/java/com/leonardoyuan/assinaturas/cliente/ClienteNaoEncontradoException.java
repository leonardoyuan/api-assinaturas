package com.leonardoyuan.assinaturas.cliente;

public class ClienteNaoEncontradoException extends RuntimeException {

	public ClienteNaoEncontradoException(Long clienteId) {
		super("Cliente %d não encontrado".formatted(clienteId));
	}

}
