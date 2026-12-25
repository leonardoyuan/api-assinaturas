package com.leonardoyuan.assinaturas.cliente;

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

@WebMvcTest(ClienteController.class)
class ClienteControllerTest {

	private static final String MARIA = """
			{"nome": "Maria", "email": "maria@exemplo.com"}
			""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ClienteService clienteService;

	@Test
	@DisplayName("POST /clientes válido: 201 com Location e o cliente no corpo")
	void criarRetorna201() throws Exception {
		when(clienteService.criar(any())).thenReturn(cliente(1L));

		mockMvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content(MARIA))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "http://localhost/clientes/1"))
				.andExpect(jsonPath("$.email").value("maria@exemplo.com"));
	}

	@Test
	@DisplayName("POST /clientes inválido: 400 listando cada campo, sem chamar o service")
	void criarInvalidoRetorna400() throws Exception {
		mockMvc.perform(post("/clientes")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nome": "", "email": "nao-e-email"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.nome").value("é obrigatório"))
				.andExpect(jsonPath("$.erros.email").value("deve ser um e-mail válido"));

		verifyNoInteractions(clienteService);
	}

	@Test
	@DisplayName("POST /clientes com e-mail repetido: 409")
	void emailRepetidoRetorna409() throws Exception {
		when(clienteService.criar(any())).thenThrow(new EmailJaCadastradoException(null));

		mockMvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content(MARIA))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Já existe um cliente com esse e-mail"));
	}

	@Test
	@DisplayName("GET /clientes/{id} que não existe: 404")
	void buscarInexistenteRetorna404() throws Exception {
		when(clienteService.buscar(99L)).thenThrow(new ClienteNaoEncontradoException(99L));

		mockMvc.perform(get("/clientes/99"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Cliente 99 não encontrado"));
	}

	private static Cliente cliente(Long id) {
		Cliente cliente = new Cliente("Maria", "maria@exemplo.com");
		ReflectionTestUtils.setField(cliente, "id", id);
		return cliente;
	}

}
