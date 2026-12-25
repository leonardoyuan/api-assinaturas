package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.Assinatura;
import com.leonardoyuan.assinaturas.assinatura.AssinaturaService;
import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CancelamentoService {

	private final AssinaturaService assinaturaService;
	private final GatewayDePagamento gateway;

	/** Cancela primeiro no Stripe: se falhar no meio, o cliente não continua sendo cobrado sem saber. */
	public Assinatura cancelar(Long assinaturaId) {
		Assinatura assinatura = assinaturaService.buscar(assinaturaId);
		if (assinatura.getStatus() == StatusAssinatura.CANCELADA) {
			return assinatura;
		}
		String assinaturaStripeId = assinatura.getAssinaturaStripeId();
		if (assinaturaStripeId == null) {
			assinaturaStripeId = fecharPagina(assinatura.getSessaoStripeId());
		}
		if (assinaturaStripeId == null) {
			cancelarSemPagamento(assinatura);
		} else {
			cancelarNoStripe(assinaturaStripeId);
		}
		return assinaturaService.buscar(assinaturaId);
	}

	/** Devolve a assinatura do Stripe se o cliente já tinha pago e o aviso ainda não chegou, ou null. */
	private String fecharPagina(String sessaoId) {
		if (sessaoId == null) {
			return null;
		}
		SessaoDePagamento sessao = gateway.buscarSessao(sessaoId);
		return switch (sessao.status()) {
			case ABERTA -> {
				gateway.encerrarSessao(sessaoId);
				yield null;
			}
			case CONCLUIDA -> {
				assinaturaService.vincular(sessaoId, sessao.assinaturaStripeId());
				yield sessao.assinaturaStripeId();
			}
			case EXPIRADA -> null;
		};
	}

	private void cancelarSemPagamento(Assinatura assinatura) {
		if (!assinaturaService.cancelarSemPagamento(assinatura.getId(), assinatura.getSessaoStripeId())) {
			throw new PagamentoNaoPermitidoException(
					"A assinatura %d mudou durante o cancelamento, tente de novo".formatted(assinatura.getId()));
		}
	}

	private void cancelarNoStripe(String assinaturaStripeId) {
		Instant consultadoEm = Instant.now();
		StatusAssinatura status = gateway.buscarStatus(assinaturaStripeId);
		// O Stripe dá erro ao cancelar duas vezes
		if (status != StatusAssinatura.CANCELADA) {
			consultadoEm = Instant.now();
			status = gateway.cancelarAssinatura(assinaturaStripeId);
		}
		assinaturaService.atualizarStatus(assinaturaStripeId, status, consultadoEm);
	}

}
