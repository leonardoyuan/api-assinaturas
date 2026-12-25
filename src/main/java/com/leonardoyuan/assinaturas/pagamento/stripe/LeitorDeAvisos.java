package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.leonardoyuan.assinaturas.pagamento.Aviso;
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

/** Confere se o aviso veio mesmo do Stripe e descobre do que ele fala. */
@Component
@RequiredArgsConstructor
public class LeitorDeAvisos {

	/** O segundo é para formas de pagamento que demoram a confirmar, como boleto. */
	private static final Set<String> AVISOS_DE_PAGAMENTO =
			Set.of("checkout.session.completed", "checkout.session.async_payment_succeeded");

	/** Cobrança que falhou ou foi paga depois chega como "updated". */
	private static final Set<String> AVISOS_DE_ASSINATURA =
			Set.of("customer.subscription.updated", "customer.subscription.deleted");

	private final StripeProperties properties;
	private final JsonMapper jsonMapper;

	/** Devolve vazio se o aviso for de um assunto que não interessa. */
	public Optional<Aviso> ler(String corpo, String assinaturaDigital) {
		conferirAssinatura(corpo, assinaturaDigital);
		JsonNode aviso = lerJson(corpo);
		// Só os IDs interessam: o formato do resto muda conforme a versão da API do Stripe
		return lerAssunto(aviso.path("type").asString(""))
				.map(assunto -> new Aviso(aviso.path("id").asString(), assunto, aviso.at("/data/object/id").asString()));
	}

	private static Optional<Aviso.Assunto> lerAssunto(String tipo) {
		if (AVISOS_DE_PAGAMENTO.contains(tipo)) {
			return Optional.of(Aviso.Assunto.PAGINA_DE_PAGAMENTO);
		}
		if (AVISOS_DE_ASSINATURA.contains(tipo)) {
			return Optional.of(Aviso.Assunto.ASSINATURA);
		}
		return Optional.empty();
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
