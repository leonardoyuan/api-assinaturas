package com.leonardoyuan.assinaturas.assinatura;

import com.leonardoyuan.assinaturas.TesteDeIntegracao;
import com.leonardoyuan.assinaturas.cliente.ClienteNaoEncontradoException;
import com.leonardoyuan.assinaturas.cliente.ClienteService;
import com.leonardoyuan.assinaturas.cliente.CriarClienteRequest;
import com.leonardoyuan.assinaturas.plano.CriarPlanoRequest;
import com.leonardoyuan.assinaturas.plano.PlanoNaoEncontradoException;
import com.leonardoyuan.assinaturas.plano.PlanoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@TesteDeIntegracao
class AssinaturaServiceIntegrationTest {

	private static final Long NAO_EXISTE = 999_999L;

	@Autowired
	private AssinaturaService assinaturaService;

	@Autowired
	private ClienteService clienteService;

	@Autowired
	private PlanoService planoService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private Long clienteId;
	private Long planoId;

	@BeforeEach
	void criarClienteEPlano() {
		clienteId = clienteService.criar(
				new CriarClienteRequest("Maria", UUID.randomUUID() + "@exemplo.com")).getId();
		planoId = planoService.criar(new CriarPlanoRequest("Mensal", new BigDecimal("29.90"))).getId();
	}

	@Test
	@DisplayName("Assinatura nova fica salva como PENDENTE")
	void salvaEBusca() {
		Long id = assinar().getId();

		Assinatura salva = assinaturaService.buscar(id);

		assertThat(salva.getClienteId()).isEqualTo(clienteId);
		assertThat(salva.getPlanoId()).isEqualTo(planoId);
		assertThat(salva.getStatus()).isEqualTo(StatusAssinatura.PENDENTE);
		assertThat(salva.getCriadoEm()).isNotNull();
	}

	@Test
	@DisplayName("Cliente ou plano que não existe: erro")
	void clienteOuPlanoInexistente() {
		assertThatThrownBy(() -> assinaturaService.criar(new CriarAssinaturaRequest(NAO_EXISTE, planoId)))
				.isInstanceOf(ClienteNaoEncontradoException.class);
		assertThatThrownBy(() -> assinaturaService.criar(new CriarAssinaturaRequest(clienteId, NAO_EXISTE)))
				.isInstanceOf(PlanoNaoEncontradoException.class);
	}

	@Test
	@DisplayName("Quem tem uma assinatura ativa não pode abrir outra")
	void segundaAssinatura() {
		mudarStatus(assinar().getId(), StatusAssinatura.ATIVA);

		assertThatThrownBy(this::assinar).isInstanceOf(AssinaturaAbertaException.class);
	}

	@Test
	@DisplayName("Depois de cancelar, o cliente pode assinar de novo")
	void assinaDeNovoDepoisDeCancelar() {
		mudarStatus(assinar().getId(), StatusAssinatura.CANCELADA);

		assertThat(assinar().getStatus()).isEqualTo(StatusAssinatura.PENDENTE);
	}

	@Test
	@DisplayName("10 pedidos ao mesmo tempo do mesmo cliente: só um vira assinatura")
	void pedidosAoMesmoTempo() throws Exception {
		CountDownLatch largada = new CountDownLatch(1);
		int sucessos = 0;
		int recusados = 0;

		try (ExecutorService executor = Executors.newFixedThreadPool(10)) {
			List<Future<Assinatura>> pedidos = new ArrayList<>();
			for (int i = 0; i < 10; i++) {
				pedidos.add(executor.submit(() -> {
					largada.await();
					return assinar();
				}));
			}
			largada.countDown();
			for (Future<Assinatura> pedido : pedidos) {
				try {
					pedido.get();
					sucessos++;
				} catch (ExecutionException ex) {
					assertThat(ex.getCause()).isInstanceOf(AssinaturaAbertaException.class);
					recusados++;
				}
			}
		}

		assertThat(sucessos).isEqualTo(1);
		assertThat(recusados).isEqualTo(9);
	}

	private Assinatura assinar() {
		return assinaturaService.criar(new CriarAssinaturaRequest(clienteId, planoId));
	}

	private void mudarStatus(Long id, StatusAssinatura status) {
		jdbcTemplate.update("UPDATE assinatura SET status = ? WHERE id = ?", status.name(), id);
	}

}
