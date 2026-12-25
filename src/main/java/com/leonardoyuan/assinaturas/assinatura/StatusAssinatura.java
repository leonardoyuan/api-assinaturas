package com.leonardoyuan.assinaturas.assinatura;

public enum StatusAssinatura {

	/** Criada, mas ainda não foi paga. */
	PENDENTE,

	/** Paga: o cliente tem acesso. */
	ATIVA,

	/** Encerrada: o cliente pode assinar de novo. */
	CANCELADA

}
