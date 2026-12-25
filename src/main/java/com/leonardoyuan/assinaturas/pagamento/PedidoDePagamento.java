package com.leonardoyuan.assinaturas.pagamento;

import java.math.BigDecimal;

/**
 * @param chaveUnica pedidos com a mesma chave geram uma página de pagamento só, mesmo se forem repetidos
 */
public record PedidoDePagamento(
		Long assinaturaId,
		String email,
		String nomeDoPlano,
		BigDecimal preco,
		String chaveUnica
) {
}
