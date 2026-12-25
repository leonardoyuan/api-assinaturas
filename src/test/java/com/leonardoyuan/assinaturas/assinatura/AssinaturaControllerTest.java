package com.leonardoyuan.assinaturas.assinatura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssinaturaController.class)
class AssinaturaControllerTest {

	private static final String PEDIDO = """
			{"clienteId": 10, "planoId": 20}
			""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AssinaturaService assinaturaService;

	@Test
	@DisplayName("POST /assinaturas válido: 201 com Location e status PENDENTE")
	void criarRetorna201() throws Exception {
		when(assinaturaService.criar(any())).thenReturn(assinatura(1L));

		mockMvc.perform(post("/assinaturas").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/assinaturas/1"))
				.andExpect(jsonPath("$.clienteId").value(10))
				.andExpect(jsonPath("$.planoId").value(20))
				.andExpect(jsonPath("$.status").value("PENDENTE"));
	}

	@Test
	@DisplayName("POST /assinaturas sem os campos: 400, sem chamar o service")
	void criarInvalidoRetorna400() throws Exception {
		mockMvc.perform(post("/assinaturas").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.clienteId").value("é obrigatório"))
				.andExpect(jsonPath("$.erros.planoId").value("é obrigatório"));

		verifyNoInteractions(assinaturaService);
	}

	@Test
	@DisplayName("POST /assinaturas com assinatura já aberta: 409")
	void assinaturaAbertaRetorna409() throws Exception {
		when(assinaturaService.criar(any())).thenThrow(new AssinaturaAbertaException(10L, null));

		mockMvc.perform(post("/assinaturas").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("O cliente 10 já tem uma assinatura aberta"));
	}

	@Test
	@DisplayName("GET /assinaturas/{id} que não existe: 404")
	void buscarInexistenteRetorna404() throws Exception {
		when(assinaturaService.buscar(99L)).thenThrow(new AssinaturaNaoEncontradaException(99L));

		mockMvc.perform(get("/assinaturas/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Assinatura 99 não encontrada"));
	}

	private static Assinatura assinatura(Long id) {
		Assinatura assinatura = new Assinatura(10L, 20L);
		ReflectionTestUtils.setField(assinatura, "id", id);
		return assinatura;
	}

}
