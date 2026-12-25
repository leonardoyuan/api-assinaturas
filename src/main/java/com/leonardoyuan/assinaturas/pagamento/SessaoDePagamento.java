package com.leonardoyuan.assinaturas.pagamento;

/** Página onde o cliente digita o cartão. A url só existe enquanto ela está aberta. */
public record SessaoDePagamento(String id, String url, Status status) {

	public enum Status {
		ABERTA, CONCLUIDA, EXPIRADA
	}

}
