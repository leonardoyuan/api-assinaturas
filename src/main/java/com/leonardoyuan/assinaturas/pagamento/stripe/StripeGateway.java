package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.leonardoyuan.assinaturas.pagamento.GatewayDePagamento;
import com.leonardoyuan.assinaturas.pagamento.PagamentoException;
import com.leonardoyuan.assinaturas.pagamento.PedidoDePagamento;
import com.leonardoyuan.assinaturas.pagamento.SessaoDePagamento;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.param.checkout.SessionCreateParams.LineItem;
import com.stripe.param.checkout.SessionCreateParams.SubscriptionData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class StripeGateway implements GatewayDePagamento {

	private static final String ASSINATURA_ID = "assinaturaId";

	private final StripeClient stripe;
	private final StripeProperties properties;

	@Override
	public SessaoDePagamento criarSessao(PedidoDePagamento pedido) {
		RequestOptions opcoes = RequestOptions.builder().setIdempotencyKey(pedido.chaveUnica()).build();
		return chamar(() -> stripe.v1().checkout().sessions().create(montarParametros(pedido), opcoes));
	}

	@Override
	public SessaoDePagamento buscarSessao(String sessaoId) {
		return chamar(() -> stripe.v1().checkout().sessions().retrieve(sessaoId));
	}

	private SessionCreateParams montarParametros(PedidoDePagamento pedido) {
		String assinaturaId = pedido.assinaturaId().toString();
		return SessionCreateParams.builder()
				.setMode(SessionCreateParams.Mode.SUBSCRIPTION)
				.setCustomerEmail(pedido.email())
				.addLineItem(LineItem.builder()
						.setQuantity(1L)
						.setPriceData(LineItem.PriceData.builder()
								.setCurrency("brl")
								.setUnitAmount(emCentavos(pedido.preco()))
								.setRecurring(LineItem.PriceData.Recurring.builder()
										.setInterval(LineItem.PriceData.Recurring.Interval.MONTH)
										.build())
								.setProductData(LineItem.PriceData.ProductData.builder()
										.setName(pedido.nomeDoPlano())
										.build())
								.build())
						.build())
				// Volta junto nos avisos do Stripe, para sabermos de qual assinatura eles falam
				.putMetadata(ASSINATURA_ID, assinaturaId)
				.setSubscriptionData(SubscriptionData.builder().putMetadata(ASSINATURA_ID, assinaturaId).build())
				.setSuccessUrl(properties.urlDeRetorno() + "/pagamento-concluido.html")
				.setCancelUrl(properties.urlDeRetorno() + "/pagamento-cancelado.html")
				.build();
	}

	/** O Stripe recebe o valor em centavos: R$ 29,90 vira 2990. */
	private static Long emCentavos(BigDecimal preco) {
		return preco.movePointRight(2).longValueExact();
	}

	private SessaoDePagamento chamar(ChamadaAoStripe chamada) {
		if (properties.semChave()) {
			throw new PagamentoException("STRIPE_SECRET_KEY não foi configurada");
		}
		try {
			Session sessao = chamada.executar();
			return new SessaoDePagamento(sessao.getId(), sessao.getUrl(), converterStatus(sessao.getStatus()),
					"paid".equals(sessao.getPaymentStatus()), sessao.getSubscription());
		} catch (StripeException ex) {
			throw new PagamentoException("Stripe respondeu com erro: status %s, código %s, pedido %s"
					.formatted(ex.getStatusCode(), ex.getCode(), ex.getRequestId()), ex);
		}
	}

	private static SessaoDePagamento.Status converterStatus(String status) {
		return switch (status) {
			case "open" -> SessaoDePagamento.Status.ABERTA;
			case "complete" -> SessaoDePagamento.Status.CONCLUIDA;
			case "expired" -> SessaoDePagamento.Status.EXPIRADA;
			case null, default -> throw new PagamentoException("Status desconhecido no Stripe: " + status);
		};
	}

	@FunctionalInterface
	private interface ChamadaAoStripe {

		Session executar() throws StripeException;

	}

}
