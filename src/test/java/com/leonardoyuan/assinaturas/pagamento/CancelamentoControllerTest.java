package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.Assinatura;
import com.leonardoyuan.assinaturas.assinatura.AssinaturaNaoEncontradaException;
import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CancelamentoController.class)
class CancelamentoControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CancelamentoService cancelamentoService;

	@Test
	@DisplayName("Cancelamento: 200 com a assinatura CANCELADA")
	void cancelarRetorna200() throws Exception {
		Assinatura assinatura = new Assinatura(10L, 20L);
		ReflectionTestUtils.setField(assinatura, "status", StatusAssinatura.CANCELADA);
		when(cancelamentoService.cancelar(1L)).thenReturn(assinatura);

		mockMvc.perform(post("/assinaturas/1/cancelamento"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELADA"));
	}

	@Test
	@DisplayName("Erros: 404 se não existe, 409 se mudou no meio e 503 se o Stripe falhar")
	void erros() throws Exception {
		when(cancelamentoService.cancelar(1L)).thenThrow(new AssinaturaNaoEncontradaException(1L));
		when(cancelamentoService.cancelar(2L)).thenThrow(new PagamentoNaoPermitidoException("tente de novo"));
		when(cancelamentoService.cancelar(3L)).thenThrow(new PagamentoException("fora do ar"));

		mockMvc.perform(post("/assinaturas/1/cancelamento")).andExpect(status().isNotFound());
		mockMvc.perform(post("/assinaturas/2/cancelamento")).andExpect(status().isConflict());
		mockMvc.perform(post("/assinaturas/3/cancelamento")).andExpect(status().isServiceUnavailable());
	}

}
