package com.leonardoyuan.assinaturas.plano;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlanoController.class)
class PlanoControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PlanoService planoService;

	@Test
	@DisplayName("POST /planos válido: 201 com Location e o plano no corpo")
	void criarRetorna201() throws Exception {
		when(planoService.criar(any())).thenReturn(plano(1L, "Mensal", "29.90"));

		mockMvc.perform(post("/planos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome": "Mensal", "preco": 29.90}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/planos/1"))
				.andExpect(jsonPath("$.nome").value("Mensal"))
				.andExpect(jsonPath("$.preco").value(29.90));
	}

	@Test
	@DisplayName("POST /planos inválido: 400 listando cada campo, sem chamar o service")
	void criarInvalidoRetorna400() throws Exception {
		mockMvc.perform(post("/planos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome": "", "preco": 0}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.nome").value("é obrigatório"))
				.andExpect(jsonPath("$.erros.preco").value("deve ser maior que zero"));

		verifyNoInteractions(planoService);
	}

	@Test
	@DisplayName("POST /planos com 3 casas decimais no preço: 400")
	void precoComCasasDemaisRetorna400() throws Exception {
		mockMvc.perform(post("/planos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome": "Mensal", "preco": 29.999}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.preco").value("deve ter no máximo 8 dígitos e 2 casas decimais"));
	}

	@Test
	@DisplayName("GET /planos/{id} que não existe: 404")
	void buscarInexistenteRetorna404() throws Exception {
		when(planoService.buscar(99L)).thenThrow(new PlanoNaoEncontradoException(99L));

		mockMvc.perform(get("/planos/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Plano 99 não encontrado"));
	}

	@Test
	@DisplayName("GET /planos: 200 com a lista")
	void listarRetorna200() throws Exception {
		when(planoService.listar()).thenReturn(List.of(plano(1L, "Mensal", "29.90"), plano(2L, "Premium", "59.90")));

		mockMvc.perform(get("/planos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[1].nome").value("Premium"));
	}

	private static Plano plano(Long id, String nome, String preco) {
		Plano plano = new Plano(nome, new BigDecimal(preco));
		ReflectionTestUtils.setField(plano, "id", id);
		return plano;
	}

}
