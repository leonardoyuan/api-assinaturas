package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import com.leonardoyuan.assinaturas.pagamento.PagamentoException;
import com.leonardoyuan.assinaturas.pagamento.PedidoDePagamento;
import com.leonardoyuan.assinaturas.pagamento.SessaoDePagamento;
import com.leonardoyuan.assinaturas.pagamento.SessaoDePagamento.Status;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Usa um servidor local no lugar do Stripe. */
class StripeGatewayTest {

	private static final PedidoDePagamento PEDIDO =
			new PedidoDePagamento(7L, "maria@exemplo.com", "Mensal", new BigDecimal("29.90"), "chave-7");

	private final Queue<Resposta> respostas = new ArrayDeque<>();
	private final List<Recebido> recebidos = new CopyOnWriteArrayList<>();
	private HttpServer servidor;

	@BeforeEach
	void ligarServidor() throws IOException {
		servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		servidor.createContext("/", this::responder);
		servidor.start();
	}

	@AfterEach
	void desligarServidor() {
		servidor.stop(0);
	}

	@Test
	@DisplayName("Cria a página com o valor em centavos, cobrança mensal e o ID da assinatura")
	void criaSessao() {
		respostas.add(new Resposta(200, sessao("open", "\"https://checkout.stripe.com/pagar\"")));

		SessaoDePagamento sessao = gateway("sk_test_falsa").criarSessao(PEDIDO);

		assertThat(sessao).isEqualTo(
				new SessaoDePagamento("cs_test_1", "https://checkout.stripe.com/pagar", Status.ABERTA, false, null));
		Recebido recebido = recebidos.getFirst();
		assertThat(recebido.caminho()).isEqualTo("POST /v1/checkout/sessions");
		assertThat(recebido.autorizacao()).isEqualTo("Bearer sk_test_falsa");
		assertThat(recebido.chaveUnica()).isEqualTo("chave-7");
		assertThat(recebido.campos()).contains(
				"mode=subscription",
				"customer_email=maria@exemplo.com",
				"line_items[0][quantity]=1",
				"line_items[0][price_data][currency]=brl",
				"line_items[0][price_data][unit_amount]=2990",
				"line_items[0][price_data][recurring][interval]=month",
				"line_items[0][price_data][product_data][name]=Mensal",
				"metadata[assinaturaId]=7",
				"subscription_data[metadata][assinaturaId]=7",
				"success_url=http://localhost:8080/pagamento-concluido.html",
				"cancel_url=http://localhost:8080/pagamento-cancelado.html");
	}

	@Test
	@DisplayName("Entende página concluída e vencida, que não têm mais link")
	void buscaSessao() {
		respostas.add(new Resposta(200, """
				{"id": "cs_test_1", "object": "checkout.session", "status": "complete", "url": null,
				 "payment_status": "paid", "subscription": "sub_1"}
				"""));
		respostas.add(new Resposta(200, sessao("expired", "null")));
		StripeGateway gateway = gateway("sk_test_falsa");

		assertThat(gateway.buscarSessao("cs_test_1")).isEqualTo(
				new SessaoDePagamento("cs_test_1", null, Status.CONCLUIDA, true, "sub_1"));
		assertThat(gateway.buscarSessao("cs_test_1").status()).isEqualTo(Status.EXPIRADA);
		assertThat(recebidos.getFirst().caminho()).isEqualTo("GET /v1/checkout/sessions/cs_test_1");
	}

	@ParameterizedTest
	@CsvSource({
			"incomplete, PENDENTE", "active, ATIVA", "trialing, ATIVA", "past_due, ATRASADA", "unpaid, ATRASADA",
			"paused, ATRASADA", "canceled, CANCELADA", "incomplete_expired, CANCELADA"
	})
	@DisplayName("Traduz o status da assinatura no Stripe para o nosso")
	void buscaStatus(String noStripe, StatusAssinatura nosso) {
		respostas.add(new Resposta(200, assinatura(noStripe)));

		assertThat(gateway("sk_test_falsa").buscarStatus("sub_1")).isEqualTo(nosso);
		assertThat(recebidos.getFirst().caminho()).isEqualTo("GET /v1/subscriptions/sub_1");
	}

	@Test
	@DisplayName("Status que o Stripe criar no futuro dá erro, em vez de liberar acesso sem querer")
	void statusDesconhecido() {
		respostas.add(new Resposta(200, assinatura("novidade")));

		assertThatThrownBy(() -> gateway("sk_test_falsa").buscarStatus("sub_1"))
				.isInstanceOf(PagamentoException.class)
				.hasMessageContaining("novidade");
	}

	@Test
	@DisplayName("Cancela a assinatura e fecha a página de pagamento")
	void cancelaEEncerra() {
		respostas.add(new Resposta(200, assinatura("canceled")));
		respostas.add(new Resposta(200, sessao("expired", "null")));
		StripeGateway gateway = gateway("sk_test_falsa");

		assertThat(gateway.cancelarAssinatura("sub_1")).isEqualTo(StatusAssinatura.CANCELADA);
		gateway.encerrarSessao("cs_test_1");

		assertThat(recebidos).extracting(Recebido::caminho).containsExactly(
				"DELETE /v1/subscriptions/sub_1", "POST /v1/checkout/sessions/cs_test_1/expire");
	}

	@Test
	@DisplayName("Falha passageira: tenta de novo sozinho, com a mesma chave")
	void tentaDeNovo() {
		respostas.add(new Resposta(503, "{}"));
		respostas.add(new Resposta(200, sessao("open", "\"https://checkout.stripe.com/pagar\"")));

		assertThat(gateway("sk_test_falsa").criarSessao(PEDIDO).status()).isEqualTo(Status.ABERTA);

		assertThat(recebidos).extracting(Recebido::chaveUnica).containsExactly("chave-7", "chave-7");
	}

	@Test
	@DisplayName("Chave recusada pelo Stripe vira PagamentoException")
	void chaveRecusada() {
		respostas.add(new Resposta(401, """
				{"error": {"type": "invalid_request_error", "message": "Invalid API Key provided"}}
				"""));

		assertThatThrownBy(() -> gateway("sk_test_errada").criarSessao(PEDIDO))
				.isInstanceOf(PagamentoException.class)
				.hasMessageContaining("401");
	}

	@Test
	@DisplayName("Sem chave configurada: avisa sem chamar o Stripe")
	void semChave() {
		assertThatThrownBy(() -> gateway("").criarSessao(PEDIDO))
				.isInstanceOf(PagamentoException.class)
				.hasMessageContaining("STRIPE_SECRET_KEY");

		assertThat(recebidos).isEmpty();
	}

	@Test
	@DisplayName("Chave de verdade é recusada, para nunca cobrar um cartão real")
	void chaveDeVerdade() {
		assertThatThrownBy(() -> gateway("sk_live_qualquer"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageNotContaining("qualquer");
	}

	private StripeGateway gateway(String chave) {
		String url = "http://localhost:" + servidor.getAddress().getPort();
		StripeProperties properties = new StripeProperties(chave, "whsec_falso", url, "http://localhost:8080");
		return new StripeGateway(new StripeConfig().stripeClient(properties), properties);
	}

	private static String sessao(String status, String url) {
		return """
				{"id": "cs_test_1", "object": "checkout.session", "status": "%s", "url": %s, "payment_status": "unpaid"}
				""".formatted(status, url);
	}

	private static String assinatura(String status) {
		return """
				{"id": "sub_1", "object": "subscription", "status": "%s"}
				""".formatted(status);
	}

	private void responder(HttpExchange troca) throws IOException {
		String corpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
		recebidos.add(new Recebido(
				troca.getRequestMethod() + " " + troca.getRequestURI().getPath(),
				troca.getRequestHeaders().getFirst("Authorization"),
				troca.getRequestHeaders().getFirst("Idempotency-Key"),
				List.of(corpo.split("&")).stream()
						.map(campo -> URLDecoder.decode(campo, StandardCharsets.UTF_8)).toList()));
		Resposta resposta = respostas.remove();
		byte[] bytes = resposta.corpo().getBytes(StandardCharsets.UTF_8);
		troca.sendResponseHeaders(resposta.status(), bytes.length);
		troca.getResponseBody().write(bytes);
		troca.close();
	}

	private record Resposta(int status, String corpo) {
	}

	private record Recebido(String caminho, String autorizacao, String chaveUnica, List<String> campos) {
	}

}
