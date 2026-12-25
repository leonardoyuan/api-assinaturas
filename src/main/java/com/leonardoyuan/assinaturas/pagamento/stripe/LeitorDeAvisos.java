package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.leonardoyuan.assinaturas.pagamento.PagamentoException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.Set;

/** Confere se o aviso veio mesmo do Stripe e descobre de qual página de pagamento ele fala. */
@Component
@RequiredArgsConstructor
public class LeitorDeAvisos {

	/** O segundo é para formas de pagamento que demoram a confirmar, como boleto. */
	private static final Set<String> AVISOS_DE_PAGAMENTO =
			Set.of("checkout.session.completed", "checkout.session.async_payment_succeeded");

	private final StripeProperties properties;
	private final JsonMapper jsonMapper;

	/** Devolve o ID da página de pagamento, ou vazio se o aviso for de outro assunto. */
	public Optional<String> lerSessaoId(String corpo, String assinaturaDigital) {
		conferirAssinatura(corpo, assinaturaDigital);
		JsonNode aviso = lerJson(corpo);
		if (!AVISOS_DE_PAGAMENTO.contains(aviso.path("type").asString(""))) {
			return Optional.empty();
		}
		// Só o ID interessa: o formato do resto muda conforme a versão da API do Stripe
		return Optional.of(aviso.at("/data/object/id").asString());
	}

	private void conferirAssinatura(String corpo, String assinaturaDigital) {
		if (properties.segredoDoWebhook() == null || properties.segredoDoWebhook().isBlank()) {
			throw new PagamentoException("STRIPE_WEBHOOK_SECRET não foi configurado");
		}
		if (assinaturaDigital == null) {
			throw new AvisoInvalidoException("aviso sem assinatura digital");
		}
		try {
			// Também recusa avisos com mais de 5 minutos, para ninguém copiar um e reenviar depois
			Webhook.Signature.verifyHeader(
					corpo, assinaturaDigital, properties.segredoDoWebhook(), Webhook.DEFAULT_TOLERANCE);
		} catch (SignatureVerificationException ex) {
			throw new AvisoInvalidoException("assinatura digital não confere");
		}
	}

	private JsonNode lerJson(String corpo) {
		try {
			return jsonMapper.readTree(corpo);
		} catch (JacksonException ex) {
			throw new AvisoInvalidoException("o conteúdo não é um JSON");
		}
	}

}
