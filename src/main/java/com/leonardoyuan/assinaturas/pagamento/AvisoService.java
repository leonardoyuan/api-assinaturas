package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.AssinaturaService;
import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Os avisos podem chegar repetidos e fora de ordem. Por isso, eles só dizem que algo mudou:
 * o status de verdade é sempre perguntado ao Stripe.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AvisoService {

	private final RegistroDeAvisos registroDeAvisos;
	private final AssinaturaService assinaturaService;
	private final GatewayDePagamento gateway;

	/** Sem @Transactional de propósito: a conexão com o banco não fica presa esperando o Stripe responder. */
	public void processar(Aviso aviso) {
		if (registroDeAvisos.jaProcessado(aviso.id())) {
			log.info("Aviso {} repetido: ignorado", aviso.id());
			return;
		}
		switch (aviso.assunto()) {
			case PAGINA_DE_PAGAMENTO -> confirmarPagamento(aviso);
			case ASSINATURA -> sincronizar(aviso, aviso.objetoId());
		}
	}

	private void confirmarPagamento(Aviso aviso) {
		SessaoDePagamento sessao = gateway.buscarSessao(aviso.objetoId());
		if (!sessao.paga()) {
			log.info("Página {} ainda não foi paga", sessao.id());
			return;
		}
		// Vincula antes de consultar o status. Assim, um cancelamento que chegou antes deste aviso não se perde
		assinaturaService.vincular(sessao.id(), sessao.assinaturaStripeId());
		sincronizar(aviso, sessao.assinaturaStripeId());
	}

	private void sincronizar(Aviso aviso, String assinaturaStripeId) {
		if (!assinaturaService.conhece(assinaturaStripeId)) {
			log.info("Assinatura {} do Stripe não está vinculada a nenhuma nossa: aviso ignorado", assinaturaStripeId);
			return;
		}
		Instant consultadoEm = Instant.now();
		StatusAssinatura status = gateway.buscarStatus(assinaturaStripeId);
		if (registroDeAvisos.aplicar(aviso.id(), assinaturaStripeId, status, consultadoEm)) {
			log.info("Assinatura {} do Stripe agora está {}", assinaturaStripeId, status);
		}
	}

}
