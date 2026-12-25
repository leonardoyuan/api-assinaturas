package com.leonardoyuan.assinaturas.pagamento;

/** A assinatura não está esperando pagamento. */
public class PagamentoNaoPermitidoException extends RuntimeException {

	public PagamentoNaoPermitidoException(String motivo) {
		super(motivo);
	}

}
