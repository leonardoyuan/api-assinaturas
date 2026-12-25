package com.leonardoyuan.assinaturas.pagamento.stripe;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("stripe")
public record StripeProperties(String chaveSecreta, String segredoDoWebhook, String url, String urlDeRetorno) {

	public StripeProperties {
		if (chaveSecreta != null && chaveSecreta.contains("_live_")) {
			throw new IllegalArgumentException("Use a chave de teste do Stripe (sk_test_...), nunca a de verdade");
		}
	}

	boolean semChave() {
		return chaveSecreta == null || chaveSecreta.isBlank();
	}

}
