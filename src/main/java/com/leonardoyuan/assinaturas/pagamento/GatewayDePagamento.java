package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;

/** Empresa que cobra o cartão. O resto do sistema só conhece esta interface, não o Stripe. */
public interface GatewayDePagamento {

	SessaoDePagamento criarSessao(PedidoDePagamento pedido);

	SessaoDePagamento buscarSessao(String sessaoId);

	/** Fecha a página, para ninguém mais pagar por ela. */
	void encerrarSessao(String sessaoId);

	/** Como a assinatura está agora na empresa de pagamento. */
	StatusAssinatura buscarStatus(String assinaturaStripeId);

	/** Cancela na hora e devolve o novo status. O cartão não é mais cobrado. */
	StatusAssinatura cancelarAssinatura(String assinaturaStripeId);

}
