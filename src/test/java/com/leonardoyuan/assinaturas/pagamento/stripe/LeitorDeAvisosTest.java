package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.leonardoyuan.assinaturas.pagamento.Aviso;
import com.leonardoyuan.assinaturas.pagamento.PagamentoException;
import com.stripe.net.Webhook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LeitorDeAvisosTest {

	private static final String SEGREDO = "whsec_falso";

	private final LeitorDeAvisos leitor = leitor(SEGREDO);

	@ParameterizedTest
	@CsvSource({
			"checkout.session.completed, PAGINA_DE_PAGAMENTO",
			"checkout.session.async_payment_succeeded, PAGINA_DE_PAGAMENTO",
			"customer.subscription.updated, ASSINATURA",
			"customer.subscription.deleted, ASSINATURA"
	})
	@DisplayName("Aviso assinado pelo Stripe: devolve o ID, o assunto e o que mudou")
	void avisoQueInteressa(String tipo, Aviso.Assunto assunto) throws Exception {
		String corpo = aviso(tipo);

		assertThat(leitor.ler(corpo, assinar(corpo, SEGREDO))).contains(new Aviso("evt_1", assunto, "cs_test_1"));
	}

	@Test
	@DisplayName("Aviso de outro assunto é ignorado")
	void outroAssunto() throws Exception {
		String corpo = aviso("customer.created");

		assertThat(leitor.ler(corpo, assinar(corpo, SEGREDO))).isEmpty();
	}

	@Test
	@DisplayName("Assinado com outro segredo: recusa")
	void segredoErrado() throws Exception {
		String corpo = aviso("checkout.session.completed");
		String assinatura = assinar(corpo, "whsec_de_um_golpista");

		assertThatThrownBy(() -> leitor.ler(corpo, assinatura)).isInstanceOf(AvisoInvalidoException.class);
	}

	@Test
	@DisplayName("Conteúdo trocado depois de assinado: recusa")
	void conteudoAlterado() throws Exception {
		String corpo = aviso("checkout.session.completed");
		String assinatura = assinar(corpo, SEGREDO);
		String alterado = corpo.replace("cs_test_1", "cs_test_2");

		assertThatThrownBy(() -> leitor.ler(alterado, assinatura)).isInstanceOf(AvisoInvalidoException.class);
	}

	@Test
	@DisplayName("Aviso antigo, copiado e reenviado por outra pessoa: recusa")
	void avisoAntigo() throws Exception {
		String corpo = aviso("checkout.session.completed");
		long dezMinutosAtras = Instant.now().minusSeconds(600).getEpochSecond();
		String assinatura = Webhook.Signature.generateSignatureHeader(corpo, SEGREDO, dezMinutosAtras);

		assertThatThrownBy(() -> leitor.ler(corpo, assinatura)).isInstanceOf(AvisoInvalidoException.class);
	}

	@Test
	@DisplayName("Sem assinatura ou com corpo que não é JSON: recusa")
	void semAssinaturaOuSemJson() throws Exception {
		String assinatura = assinar("isso não é json", SEGREDO);

		assertThatThrownBy(() -> leitor.ler(aviso("checkout.session.completed"), null))
				.isInstanceOf(AvisoInvalidoException.class);
		assertThatThrownBy(() -> leitor.ler("isso não é json", assinatura))
				.isInstanceOf(AvisoInvalidoException.class);
	}

	@Test
	@DisplayName("Sem segredo configurado: nunca aceita sem conferir")
	void semSegredo() throws Exception {
		String corpo = aviso("checkout.session.completed");
		String assinatura = assinar(corpo, SEGREDO);

		assertThatThrownBy(() -> leitor("").ler(corpo, assinatura))
				.isInstanceOf(PagamentoException.class)
				.hasMessageContaining("STRIPE_WEBHOOK_SECRET");
	}

	private static LeitorDeAvisos leitor(String segredo) {
		return new LeitorDeAvisos(
				new StripeProperties("sk_test_falsa", segredo, "http://localhost", "http://localhost"),
				JsonMapper.builder().build());
	}

	private static String assinar(String corpo, String segredo) throws Exception {
		return Webhook.Signature.generateSignatureHeader(corpo, segredo);
	}

	/** A versão antiga da API garante que não dependemos do formato exato do aviso. */
	private static String aviso(String tipo) {
		return """
				{"id": "evt_1", "object": "event", "api_version": "2020-08-27", "type": "%s",
				 "data": {"object": {"id": "cs_test_1", "object": "checkout.session"}}}
				""".formatted(tipo);
	}

}
