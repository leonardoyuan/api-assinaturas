package com.leonardoyuan.assinaturas.pagamento;

/** Não deu para falar com a empresa de pagamento, ou ela recusou o pedido. */
public class PagamentoException extends RuntimeException {

	public PagamentoException(String mensagem) {
		super(mensagem);
	}

	public PagamentoException(String mensagem, Throwable causa) {
		super(mensagem, causa);
	}

}
