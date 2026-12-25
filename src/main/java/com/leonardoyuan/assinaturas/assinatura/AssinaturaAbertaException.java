package com.leonardoyuan.assinaturas.assinatura;

/** O cliente já tem uma assinatura que não foi cancelada. */
public class AssinaturaAbertaException extends RuntimeException {

	public AssinaturaAbertaException(Long clienteId, Throwable causa) {
		super("O cliente %d já tem uma assinatura aberta".formatted(clienteId), causa);
	}

}
