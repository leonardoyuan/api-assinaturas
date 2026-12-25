package com.leonardoyuan.assinaturas.pagamento;

/** Empresa que cobra o cartão. O resto do sistema só conhece esta interface, não o Stripe. */
public interface GatewayDePagamento {

	SessaoDePagamento criarSessao(PedidoDePagamento pedido);

	SessaoDePagamento buscarSessao(String sessaoId);

}
