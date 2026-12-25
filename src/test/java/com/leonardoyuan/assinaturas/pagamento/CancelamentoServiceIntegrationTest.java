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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@TesteDeIntegracao
class CancelamentoServiceIntegrationTest {

	@Autowired
	private CancelamentoService cancelamentoService;

	@Autowired
	private AssinaturaService assinaturaService;

	@Autowired
	private ClienteService clienteService;

	@Autowired
	private PlanoService planoService;

	@MockitoBean
	private GatewayDePagamento gateway;

	private final String sessaoId = "cs_test_" + UUID.randomUUID();
	private final String assinaturaStripeId = "sub_" + UUID.randomUUID();
	private Long clienteId;
	private Long planoId;
	private Long assinaturaId;

	@BeforeEach
	void criarAssinatura() {
		clienteId = clienteService.criar(
				new CriarClienteRequest("Maria", UUID.randomUUID() + "@exemplo.com")).getId();
		planoId = planoService.criar(new CriarPlanoRequest("Mensal", new BigDecimal("29.90"))).getId();
		assinaturaId = assinar();
	}

	@Test
	@DisplayName("Assinatura ativa: cancela no Stripe, e o cliente pode assinar de novo")
	void cancelaAtiva() {
		ativar();
		when(gateway.buscarStatus(assinaturaStripeId)).thenReturn(StatusAssinatura.ATIVA);
		when(gateway.cancelarAssinatura(assinaturaStripeId)).thenReturn(StatusAssinatura.CANCELADA);

		Assinatura cancelada = cancelamentoService.cancelar(assinaturaId);

		assertThat(cancelada.getStatus()).isEqualTo(StatusAssinatura.CANCELADA);
		assertThat(assinar()).isNotEqualTo(assinaturaId);
	}

	@Test
	@DisplayName("Já cancelada no Stripe: só atualiza aqui, sem cancelar de novo")
	void jaCanceladaNoStripe() {
		ativar();
		when(gateway.buscarStatus(assinaturaStripeId)).thenReturn(StatusAssinatura.CANCELADA);

		assertThat(cancelamentoService.cancelar(assinaturaId).getStatus()).isEqualTo(StatusAssinatura.CANCELADA);

		verify(gateway, never()).cancelarAssinatura(any());
	}

	@Test
	@DisplayName("Stripe fora do ar: a assinatura continua ATIVA, para tentar de novo")
	void stripeForaDoAr() {
		ativar();
		when(gateway.buscarStatus(assinaturaStripeId)).thenReturn(StatusAssinatura.ATIVA);
		when(gateway.cancelarAssinatura(assinaturaStripeId)).thenThrow(new PagamentoException("fora do ar"));

		assertThatThrownBy(() -> cancelamentoService.cancelar(assinaturaId)).isInstanceOf(PagamentoException.class);

		assertThat(status()).isEqualTo(StatusAssinatura.ATIVA);
	}

	@Test
	@DisplayName("Nunca pediu o link: cancela sem chamar o Stripe. Cancelar de novo não muda nada")
	void cancelaSemPagina() {
		cancelamentoService.cancelar(assinaturaId);
		cancelamentoService.cancelar(assinaturaId);

		assertThat(status()).isEqualTo(StatusAssinatura.CANCELADA);
		verifyNoInteractions(gateway);
	}

	@Test
	@DisplayName("Link ainda aberto: fecha a página antes, para ninguém pagar por ela")
	void fechaPaginaAberta() {
		assinaturaService.registrarSessao(assinaturaId, sessaoId);
		when(gateway.buscarSessao(sessaoId)).thenReturn(pagina(Status.ABERTA, null));

		cancelamentoService.cancelar(assinaturaId);

		verify(gateway).encerrarSessao(sessaoId);
		assertThat(status()).isEqualTo(StatusAssinatura.CANCELADA);
	}

	@Test
	@DisplayName("Já pagou, mas o aviso ainda não chegou: cancela no Stripe também")
	void pagouMasAvisoNaoChegou() {
		assinaturaService.registrarSessao(assinaturaId, sessaoId);
		when(gateway.buscarSessao(sessaoId)).thenReturn(pagina(Status.CONCLUIDA, assinaturaStripeId));
		when(gateway.buscarStatus(assinaturaStripeId)).thenReturn(StatusAssinatura.ATIVA);
		when(gateway.cancelarAssinatura(assinaturaStripeId)).thenReturn(StatusAssinatura.CANCELADA);

		cancelamentoService.cancelar(assinaturaId);

		verify(gateway).cancelarAssinatura(assinaturaStripeId);
		assertThat(status()).isEqualTo(StatusAssinatura.CANCELADA);
	}

	@Test
	@DisplayName("Outro link foi criado durante o cancelamento: não cancela, pede para tentar de novo")
	void linkNovoDuranteOCancelamento() {
		assinaturaService.registrarSessao(assinaturaId, sessaoId);
		when(gateway.buscarSessao(sessaoId)).thenAnswer(chamada -> {
			assinaturaService.registrarSessao(assinaturaId, "cs_nova_" + sessaoId);
			return pagina(Status.EXPIRADA, null);
		});

		assertThatThrownBy(() -> cancelamentoService.cancelar(assinaturaId))
				.isInstanceOf(PagamentoNaoPermitidoException.class)
				.hasMessageContaining("tente de novo");

		assertThat(status()).isEqualTo(StatusAssinatura.PENDENTE);
	}

	private Long assinar() {
		return assinaturaService.criar(new CriarAssinaturaRequest(clienteId, planoId)).getId();
	}

	private void ativar() {
		assinaturaService.registrarSessao(assinaturaId, sessaoId);
		assinaturaService.vincular(sessaoId, assinaturaStripeId);
		assinaturaService.atualizarStatus(assinaturaStripeId, StatusAssinatura.ATIVA, Instant.now());
	}

	private SessaoDePagamento pagina(Status status, String assinaturaStripeId) {
		return new SessaoDePagamento(sessaoId, null, status, assinaturaStripeId != null, assinaturaStripeId);
	}

	private StatusAssinatura status() {
		return assinaturaService.buscar(assinaturaId).getStatus();
	}

}
