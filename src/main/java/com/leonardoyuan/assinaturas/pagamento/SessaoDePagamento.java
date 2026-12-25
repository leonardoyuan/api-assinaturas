package com.leonardoyuan.assinaturas.pagamento;

/**
 * Página onde o cliente digita o cartão.
 *
 * @param url                só existe enquanto a página está aberta
 * @param assinaturaStripeId só existe depois que o cliente conclui o pagamento
 */
public record SessaoDePagamento(String id, String url, Status status, boolean paga, String assinaturaStripeId) {

	public enum Status {
		ABERTA, CONCLUIDA, EXPIRADA
	}

}
