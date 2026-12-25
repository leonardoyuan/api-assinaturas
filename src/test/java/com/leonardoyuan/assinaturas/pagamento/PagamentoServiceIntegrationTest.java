package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.TesteDeIntegracao;
import com.leonardoyuan.assinaturas.assinatura.Assinatura;
import com.leonardoyuan.assinaturas.assinatura.AssinaturaService;
import com.leonardoyuan.assinaturas.assinatura.CriarAssinaturaRequest;
import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import com.leonardoyuan.assinaturas.cliente.ClienteService;
import com.leonardoyuan.assinaturas.cliente.CriarClienteRequest;
import com.leonardoyuan.assinaturas.pagamento.SessaoDePagamento.Status;
import com.leonardoyuan.assinaturas.plano.CriarPlanoRequest;
import com.leonardoyuan.assinaturas.plano.PlanoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@TesteDeIntegracao
class PagamentoServiceIntegrationTest {

	@Autowired
	private PagamentoService pagamentoService;

	@Autowired
	private AssinaturaService assinaturaService;

	@Autowired
	private ClienteService clienteService;

	@Autowired
	private PlanoService planoService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@MockitoBean
	private GatewayDePagamento gateway;

	private final String email = UUID.randomUUID() + "@exemplo.com";
	private final String sessaoId = "cs_test_" + UUID.randomUUID();
	private Long assinaturaId;

	@BeforeEach
	void criarAssinatura() {
		Long clienteId = clienteService.criar(new CriarClienteRequest("Maria", email)).getId();
		Long planoId = planoService.criar(new CriarPlanoRequest("Mensal", new BigDecimal("29.90"))).getId();
		assinaturaId = assinaturaService.criar(new CriarAssinaturaRequest(clienteId, planoId)).getId();
	}

	@Test
	@DisplayName("Gera o link com os dados da assinatura, que continua PENDENTE")
	void geraLink() {
		when(gateway.criarSessao(any())).thenReturn(aberta(sessaoId));

		String url = pagamentoService.gerarLink(assinaturaId);

		assertThat(url).isEqualTo("https://stripe.test/" + sessaoId);
		PedidoDePagamento pedido = pedidosEnviados(1).getFirst();
		assertThat(pedido.assinaturaId()).isEqualTo(assinaturaId);
		assertThat(pedido.email()).isEqualTo(email);
		assertThat(pedido.nomeDoPlano()).isEqualTo("Mensal");
		assertThat(pedido.preco()).isEqualByComparingTo("29.90");
		assertThat(assinaturaService.buscar(assinaturaId).getSessaoStripeId()).isEqualTo(sessaoId);
		assertThat(assinaturaService.buscar(assinaturaId).getStatus()).isEqualTo(StatusAssinatura.PENDENTE);
	}

	@Test
	@DisplayName("Pedir de novo com o link valendo devolve o mesmo, sem criar outro")
	void reaproveitaLinkAberto() {
		when(gateway.criarSessao(any())).thenReturn(aberta(sessaoId));
		when(gateway.buscarSessao(sessaoId)).thenReturn(aberta(sessaoId));

		String primeiro = pagamentoService.gerarLink(assinaturaId);
		String segundo = pagamentoService.gerarLink(assinaturaId);

		assertThat(segundo).isEqualTo(primeiro);
		pedidosEnviados(1);
	}

	@Test
	@DisplayName("Link vencido: cria outro, com uma chave diferente")
	void linkVencido() {
		String novaSessao = "cs_test_" + UUID.randomUUID();
		when(gateway.criarSessao(any())).thenReturn(aberta(sessaoId), aberta(novaSessao));
		when(gateway.buscarSessao(sessaoId)).thenReturn(new SessaoDePagamento(sessaoId, null, Status.EXPIRADA, false, null));

		pagamentoService.gerarLink(assinaturaId);
		String url = pagamentoService.gerarLink(assinaturaId);

		assertThat(url).endsWith(novaSessao);
		List<PedidoDePagamento> pedidos = pedidosEnviados(2);
		assertThat(pedidos.get(0).chaveUnica()).isNotEqualTo(pedidos.get(1).chaveUnica());
		assertThat(assinaturaService.buscar(assinaturaId).getSessaoStripeId()).isEqualTo(novaSessao);
	}

	@Test
	@DisplayName("Já pagou e está esperando a confirmação: não gera outro link")
	void pagamentoJaEnviado() {
		when(gateway.criarSessao(any())).thenReturn(aberta(sessaoId));
		when(gateway.buscarSessao(sessaoId)).thenReturn(concluida(true));
		pagamentoService.gerarLink(assinaturaId);

		assertThatThrownBy(() -> pagamentoService.gerarLink(assinaturaId))
				.isInstanceOf(PagamentoNaoPermitidoException.class)
				.hasMessageContaining("sendo confirmado");

		pedidosEnviados(1);
	}

	@Test
	@DisplayName("Assinatura ativa não pode ser paga de novo")
	void assinaturaAtiva() {
		jdbcTemplate.update("UPDATE assinatura SET status = 'ATIVA' WHERE id = ?", assinaturaId);

		assertThatThrownBy(() -> pagamentoService.gerarLink(assinaturaId))
				.isInstanceOf(PagamentoNaoPermitidoException.class);

		verifyNoInteractions(gateway);
	}

	@Test
	@DisplayName("Se o Stripe falhar, dá para tentar de novo com a mesma chave")
	void tentaDeNovoDepoisDaFalha() {
		when(gateway.criarSessao(any())).thenThrow(new PagamentoException("fora do ar")).thenReturn(aberta(sessaoId));

		assertThatThrownBy(() -> pagamentoService.gerarLink(assinaturaId)).isInstanceOf(PagamentoException.class);
		assertThat(pagamentoService.gerarLink(assinaturaId)).endsWith(sessaoId);

		List<PedidoDePagamento> pedidos = pedidosEnviados(2);
		assertThat(pedidos.get(0).chaveUnica()).isEqualTo(pedidos.get(1).chaveUnica());
		verify(gateway, never()).buscarSessao(any());
	}

	@Test
	@DisplayName("Pagamento confirmado ativa a assinatura, e um aviso repetido não muda nada")
	void confirmaPagamento() {
		when(gateway.criarSessao(any())).thenReturn(aberta(sessaoId));
		pagamentoService.gerarLink(assinaturaId);
		when(gateway.buscarSessao(sessaoId)).thenReturn(concluida(true));

		pagamentoService.confirmarPagamento(sessaoId);
		pagamentoService.confirmarPagamento(sessaoId);

		Assinatura assinatura = assinaturaService.buscar(assinaturaId);
		assertThat(assinatura.getStatus()).isEqualTo(StatusAssinatura.ATIVA);
		assertThat(assinatura.getAssinaturaStripeId()).isEqualTo("sub_" + sessaoId);
	}

	@Test
	@DisplayName("Página concluída mas ainda não paga, como um boleto: continua PENDENTE")
	void concluidaSemPagamento() {
		when(gateway.criarSessao(any())).thenReturn(aberta(sessaoId));
		pagamentoService.gerarLink(assinaturaId);
		when(gateway.buscarSessao(sessaoId)).thenReturn(concluida(false));

		pagamentoService.confirmarPagamento(sessaoId);

		assertThat(assinaturaService.buscar(assinaturaId).getStatus()).isEqualTo(StatusAssinatura.PENDENTE);
	}

	@Test
	@DisplayName("Aviso de uma página que não é nossa é ignorado, sem erro")
	void paginaDesconhecida() {
		when(gateway.buscarSessao(sessaoId)).thenReturn(concluida(true));

		pagamentoService.confirmarPagamento(sessaoId);

		assertThat(assinaturaService.buscar(assinaturaId).getStatus()).isEqualTo(StatusAssinatura.PENDENTE);
	}

	private List<PedidoDePagamento> pedidosEnviados(int quantidade) {
		ArgumentCaptor<PedidoDePagamento> pedidos = ArgumentCaptor.forClass(PedidoDePagamento.class);
		verify(gateway, times(quantidade)).criarSessao(pedidos.capture());
		return pedidos.getAllValues();
	}

	private SessaoDePagamento concluida(boolean paga) {
		return new SessaoDePagamento(sessaoId, null, Status.CONCLUIDA, paga, "sub_" + sessaoId);
	}

	private static SessaoDePagamento aberta(String id) {
		return new SessaoDePagamento(id, "https://stripe.test/" + id, Status.ABERTA, false, null);
	}

}
