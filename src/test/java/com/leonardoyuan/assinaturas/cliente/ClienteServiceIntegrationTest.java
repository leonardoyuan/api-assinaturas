package com.leonardoyuan.assinaturas.cliente;

import com.leonardoyuan.assinaturas.TesteDeIntegracao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@TesteDeIntegracao
class ClienteServiceIntegrationTest {

	@Autowired
	private ClienteService clienteService;

	@Test
	@DisplayName("Cliente cadastrado fica salvo, com o e-mail em minúsculas")
	void salvaEBusca() {
		Long id = clienteService.criar(new CriarClienteRequest("Ana", "Ana@Exemplo.com")).getId();

		Cliente salvo = clienteService.buscar(id);

		assertThat(salvo.getNome()).isEqualTo("Ana");
		assertThat(salvo.getEmail()).isEqualTo("ana@exemplo.com");
		assertThat(salvo.getCriadoEm()).isNotNull();
	}

	@Test
	@DisplayName("E-mail repetido é recusado, mesmo com letras maiúsculas")
	void emailRepetido() {
		clienteService.criar(new CriarClienteRequest("Bia", "bia@exemplo.com"));

		assertThatThrownBy(() -> clienteService.criar(new CriarClienteRequest("Outra Bia", "BIA@exemplo.com")))
				.isInstanceOf(EmailJaCadastradoException.class);
	}

}
