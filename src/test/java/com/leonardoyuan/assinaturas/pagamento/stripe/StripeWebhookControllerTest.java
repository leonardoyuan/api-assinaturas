package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.leonardoyuan.assinaturas.pagamento.PagamentoException;
import com.leonardoyuan.assinaturas.pagamento.Aviso;
import com.leonardoyuan.assinaturas.pagamento.AvisoService;
import com.stripe.net.Webhook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StripeWebhookController.class,
		properties = {"stripe.chave-secreta=", "stripe.segredo-do-webhook=" + StripeWebhookControllerTest.SEGREDO})
@Import(LeitorDeAvisos.class)
@EnableConfigurationProperties(StripeProperties.class)
class StripeWebhookControllerTest {

	static final String SEGREDO = "whsec_falso";

	/** Com acento, para garantir que o texto chega igual ao que foi assinado. */
	private static final String AVISO = """
			{"id": "evt_1", "object": "event", "type": "checkout.session.completed",
			 "data": {"object": {"id": "cs_test_1", "object": "checkout.session", "nome": "João Conceição"}}}
			""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AvisoService avisoService;

	@Test
	@DisplayName("Aviso assinado pelo Stripe: 200 e trata o aviso")
	void avisoValidoRetorna200() throws Exception {
		mockMvc.perform(aviso().header("Stripe-Signature", Webhook.Signature.generateSignatureHeader(AVISO, SEGREDO)))
				.andExpect(status().isOk());

		verify(avisoService).processar(new Aviso("evt_1", Aviso.Assunto.PAGINA_DE_PAGAMENTO, "cs_test_1"));
	}

	@Test
	@DisplayName("Aviso falso ou sem assinatura: 400, sem mexer em nada")
	void avisoFalsoRetorna400() throws Exception {
		mockMvc.perform(aviso().header("Stripe-Signature", "t=1,v1=inventada"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Aviso inválido"));
		mockMvc.perform(aviso()).andExpect(status().isBadRequest());

		verifyNoInteractions(avisoService);
	}

	@Test
	@DisplayName("Falha ao confirmar: 503, para o Stripe mandar o aviso de novo")
	void falhaRetorna503() throws Exception {
		doThrow(new PagamentoException("fora do ar")).when(avisoService).processar(any());

		mockMvc.perform(aviso().header("Stripe-Signature", Webhook.Signature.generateSignatureHeader(AVISO, SEGREDO)))
				.andExpect(status().isServiceUnavailable());
	}

	private static MockHttpServletRequestBuilder aviso() {
		return post("/webhooks/stripe")
				.contentType(MediaType.APPLICATION_JSON)
				.content(AVISO.getBytes(StandardCharsets.UTF_8));
	}

}
