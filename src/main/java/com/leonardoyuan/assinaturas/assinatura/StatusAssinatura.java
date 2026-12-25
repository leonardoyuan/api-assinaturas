package com.leonardoyuan.assinaturas.assinatura;

public enum StatusAssinatura {

	/** Criada, mas ainda não foi paga. */
	PENDENTE,

	/** Paga: o cliente tem acesso. */
	ATIVA,

	/** A cobrança do mês falhou. Volta a ser ATIVA se o cliente pagar. */
	ATRASADA,

	/** Encerrada: não volta mais, mas o cliente pode assinar de novo. */
	CANCELADA
}
