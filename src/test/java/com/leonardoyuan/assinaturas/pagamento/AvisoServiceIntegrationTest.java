package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.TesteDeIntegracao;
import com.leonardoyuan.assinaturas.assinatura.AssinaturaService;
import com.leonardoyuan.assinaturas.assinatura.CriarAssinaturaRequest;
import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import com.leonardoyuan.assinaturas.cliente.ClienteService;
import com.leonardoyuan.assinaturas.cliente.CriarClienteRequest;
import com.leonardoyuan.assinaturas.pagamento.Aviso.Assunto;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@TesteDeIntegracao
class AvisoServiceIntegrationTest {

	@Autowired
	private AvisoService avisoService;

	@Autowired
	private RegistroDeAvisos registroDeAvisos;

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
	private Long assinaturaId;

	@BeforeEach
	void criarAssinaturaComPagina() {
		Long clienteId = clienteService.criar(
				new CriarClienteRequest("Maria", UUID.randomUUID() + "@exemplo.com")).getId();
		Long planoId = planoService.criar(new CriarPlanoRequest("Mensal", new BigDecimal("29.90"))).getId();
		assinaturaId = assinaturaService.criar(new CriarAssinaturaRequest(clienteId, planoId)).getId();
		assinaturaService.registrarSessao(assinaturaId, sessaoId);
		pagina(true);
	}

	@Test
	@DisplayName("Pagamento confirmado: a assinatura vira ATIVA")
	void pagamentoConfirmado() {
		ativar();

		assertThat(status()).isEqualTo(StatusAssinatura.ATIVA);
		assertThat(assinaturaService.buscar(assinaturaId).getAssinaturaStripeId()).isEqualTo(assinaturaStripeId);
	}

	@Test
	@DisplayName("Página concluída mas ainda não paga, como um boleto: continua PENDENTE")
	void paginaSemPagamento() {
		pagina(false);

		avisoService.processar(avisoDaPagina());

		assertThat(status()).isEqualTo(StatusAssinatura.PENDENTE);
	}

	@Test
	@DisplayName("Página ou assinatura que não é nossa é ignorada, sem erro")
	void avisoDeOutroSistema() {
		when(gateway.buscarSessao("cs_de_outro")).thenReturn(
				new SessaoDePagamento("cs_de_outro", null, Status.CONCLUIDA, true, "sub_de_outro"));

		avisoService.processar(new Aviso(novoId(), Assunto.PAGINA_DE_PAGAMENTO, "cs_de_outro"));
		avisoService.processar(new Aviso(novoId(), Assunto.ASSINATURA, "sub_de_outro"));

		assertThat(status()).isEqualTo(StatusAssinatura.PENDENTE);
		verify(gateway, never()).buscarStatus(any());
	}

	@Test
	@DisplayName("Aviso repetido é ignorado, sem nem consultar o Stripe")
	void avisoRepetido() {
		ativar();
		Aviso aviso = avisoDaAssinatura();
		noStripeEsta(StatusAssinatura.ATRASADA);
		avisoService.processar(aviso);
		noStripeEsta(StatusAssinatura.ATIVA);

		avisoService.processar(aviso);

		assertThat(status()).isEqualTo(StatusAssinatura.ATRASADA);
		verify(gateway, times(2)).buscarStatus(assinaturaStripeId);
	}

	@Test
	@DisplayName("O mesmo aviso 10 vezes ao mesmo tempo: só conta uma vez")
	void avisoRepetidoAoMesmoTempo() throws Exception {
		ativar();
		String avisoId = novoId();
		CountDownLatch largada = new CountDownLatch(1);
		int aplicados = 0;

		try (ExecutorService executor = Executors.newFixedThreadPool(10)) {
			List<Future<Boolean>> tentativas = new ArrayList<>();
			for (int i = 0; i < 10; i++) {
				// Status alternados: sem a trava, mais de um conseguiria mudar a assinatura
				StatusAssinatura status = i % 2 == 0 ? StatusAssinatura.ATRASADA : StatusAssinatura.CANCELADA;
				tentativas.add(executor.submit(() -> {
					largada.await();
					return registroDeAvisos.aplicar(avisoId, assinaturaStripeId, status, Instant.now());
				}));
			}
			largada.countDown();
			for (Future<Boolean> tentativa : tentativas) {
				if (tentativa.get()) {
					aplicados++;
				}
			}
		}

		assertThat(aplicados).isEqualTo(1);
	}

	@Test
	@DisplayName("Se o Stripe falhar, o aviso não conta como tratado e funciona na próxima vez")
	void falhaNoMeio() {
		Aviso aviso = avisoDaPagina();
		when(gateway.buscarStatus(assinaturaStripeId))
				.thenThrow(new PagamentoException("fora do ar"))
				.thenReturn(StatusAssinatura.ATIVA);

		assertThatThrownBy(() -> avisoService.processar(aviso)).isInstanceOf(PagamentoException.class);
		assertThat(registroDeAvisos.jaProcessado(aviso.id())).isFalse();
		assertThat(status()).isEqualTo(StatusAssinatura.PENDENTE);

		avisoService.processar(aviso);

		assertThat(status()).isEqualTo(StatusAssinatura.ATIVA);
	}

	@Test
	@DisplayName("Cobrança do mês recusada: ATRASADA. Se o cliente pagar depois: ATIVA de novo")
	void cobrancaRecusadaEPagaDepois() {
		ativar();

		noStripeEsta(StatusAssinatura.ATRASADA);
		avisoService.processar(avisoDaAssinatura());
		assertThat(status()).isEqualTo(StatusAssinatura.ATRASADA);

		noStripeEsta(StatusAssinatura.ATIVA);
		avisoService.processar(avisoDaAssinatura());
		assertThat(status()).isEqualTo(StatusAssinatura.ATIVA);
	}

	@Test
	@DisplayName("Fora de ordem: o cancelamento chega antes do pagamento e não se perde")
	void cancelamentoAntesDoPagamento() {
		noStripeEsta(StatusAssinatura.CANCELADA);

		avisoService.processar(avisoDaAssinatura());
		assertThat(status()).isEqualTo(StatusAssinatura.PENDENTE);

		avisoService.processar(avisoDaPagina());
		assertThat(status()).isEqualTo(StatusAssinatura.CANCELADA);
	}

	@Test
	@DisplayName("Duas respostas se cruzam: vale a da consulta mais recente")
	void respostasCruzadas() {
		ativar();
		when(gateway.buscarStatus(assinaturaStripeId))
				.thenAnswer(primeiraConsulta -> {
					// Enquanto esta resposta não chega, o cliente paga e outro aviso é tratado
					avisoService.processar(avisoDaAssinatura());
					return StatusAssinatura.ATRASADA;
				})
				.thenReturn(StatusAssinatura.ATIVA);

		avisoService.processar(avisoDaAssinatura());

		assertThat(status()).isEqualTo(StatusAssinatura.ATIVA);
	}

	@Test
	@DisplayName("Assinatura cancelada não volta a ser ATIVA")
	void canceladaNaoVolta() {
		ativar();
		noStripeEsta(StatusAssinatura.CANCELADA);
		avisoService.processar(avisoDaAssinatura());

		noStripeEsta(StatusAssinatura.ATIVA);
		avisoService.processar(avisoDaAssinatura());

		assertThat(status()).isEqualTo(StatusAssinatura.CANCELADA);
	}

	private void ativar() {
		noStripeEsta(StatusAssinatura.ATIVA);
		avisoService.processar(avisoDaPagina());
	}

	private void noStripeEsta(StatusAssinatura status) {
		when(gateway.buscarStatus(assinaturaStripeId)).thenReturn(status);
	}

	private void pagina(boolean paga) {
		when(gateway.buscarSessao(sessaoId)).thenReturn(
				new SessaoDePagamento(sessaoId, null, Status.CONCLUIDA, paga, assinaturaStripeId));
	}

	private Aviso avisoDaPagina() {
		return new Aviso(novoId(), Assunto.PAGINA_DE_PAGAMENTO, sessaoId);
	}

	private Aviso avisoDaAssinatura() {
		return new Aviso(novoId(), Assunto.ASSINATURA, assinaturaStripeId);
	}

	private static String novoId() {
		return "evt_" + UUID.randomUUID();
	}

	private StatusAssinatura status() {
		return assinaturaService.buscar(assinaturaId).getStatus();
	}

}
