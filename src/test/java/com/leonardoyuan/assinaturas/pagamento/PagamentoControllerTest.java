package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.AssinaturaNaoEncontradaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PagamentoController.class)
class PagamentoControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PagamentoService pagamentoService;

	@Test
	@DisplayName("Assinatura pendente: 200 com o link")
	void gerarLinkRetorna200() throws Exception {
		when(pagamentoService.gerarLink(1L)).thenReturn("https://checkout.stripe.com/pagar");

		mockMvc.perform(post("/assinaturas/1/pagamento"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.url").value("https://checkout.stripe.com/pagar"));
	}

	@Test
	@DisplayName("Assinatura que não existe: 404")
	void inexistenteRetorna404() throws Exception {
		when(pagamentoService.gerarLink(99L)).thenThrow(new AssinaturaNaoEncontradaException(99L));

		mockMvc.perform(post("/assinaturas/99/pagamento")).andExpect(status().isNotFound());
	}

	@Test
	@DisplayName("Assinatura que não espera pagamento: 409")
	void naoPermitidoRetorna409() throws Exception {
		when(pagamentoService.gerarLink(1L)).thenThrow(new PagamentoNaoPermitidoException("Já está paga"));

		mockMvc.perform(post("/assinaturas/1/pagamento"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Já está paga"));
	}

	@Test
	@DisplayName("Stripe fora do ar: 503, sem mostrar detalhes internos")
	void stripeForaDoArRetorna503() throws Exception {
		when(pagamentoService.gerarLink(1L)).thenThrow(new PagamentoException("detalhe interno"));

		mockMvc.perform(post("/assinaturas/1/pagamento"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.title").value("Pagamento indisponível"))
				.andExpect(content().string(not(containsString("detalhe interno"))));
	}

}
