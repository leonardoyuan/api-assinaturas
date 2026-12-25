package com.leonardoyuan.assinaturas.assinatura;

import com.leonardoyuan.assinaturas.cliente.ClienteService;
import com.leonardoyuan.assinaturas.plano.PlanoService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AssinaturaService {

	private final AssinaturaRepository assinaturaRepository;
	private final ClienteService clienteService;
	private final PlanoService planoService;

	@Transactional
	public Assinatura criar(CriarAssinaturaRequest request) {
		Long clienteId = clienteService.buscar(request.clienteId()).getId();
		Long planoId = planoService.buscar(request.planoId()).getId();
		try {
			return assinaturaRepository.saveAndFlush(new Assinatura(clienteId, planoId));
		} catch (DataIntegrityViolationException ex) {
			// Cliente e plano existem, então só pode ser a regra de uma assinatura aberta por cliente.
			// Quem garante é o banco: funciona mesmo com dois pedidos ao mesmo tempo.
			throw new AssinaturaAbertaException(clienteId, ex);
		}
	}

	@Transactional(readOnly = true)
	public Assinatura buscar(Long id) {
		return assinaturaRepository.findById(id)
				.orElseThrow(() -> new AssinaturaNaoEncontradaException(id));
	}

	/** Devolve false se a assinatura foi cancelada enquanto a página era criada. */
	@Transactional
	public boolean registrarSessao(Long id, String sessaoStripeId) {
		Assinatura assinatura = travar(id);
		if (assinatura.getStatus() != StatusAssinatura.PENDENTE) {
			return false;
		}
		assinatura.registrarSessao(sessaoStripeId);
		return true;
	}

	/** Liga a nossa assinatura à do Stripe. Se a página de pagamento não for nossa, não faz nada. */
	@Transactional
	public void vincular(String sessaoStripeId, String assinaturaStripeId) {
		assinaturaRepository.buscarPelaSessaoParaAlterar(sessaoStripeId)
				.ifPresent(assinatura -> assinatura.vincular(assinaturaStripeId));
	}

	@Transactional(readOnly = true)
	public boolean conhece(String assinaturaStripeId) {
		return assinaturaRepository.existsByAssinaturaStripeId(assinaturaStripeId);
	}

	/** Devolve false se o status não mudou. */
	@Transactional
	public boolean atualizarStatus(String assinaturaStripeId, StatusAssinatura novo, Instant consultadoEm) {
		return assinaturaRepository.buscarPelaAssinaturaStripeParaAlterar(assinaturaStripeId)
				.map(assinatura -> assinatura.atualizarStatus(novo, consultadoEm))
				.orElse(false);
	}

	/**
	 * Cancela uma assinatura que nunca foi paga.
	 *
	 * @param sessaoEncerrada página que já foi fechada no Stripe. Se surgiu outra nesse meio tempo,
	 *                        devolve false, porque o cliente ainda conseguiria pagar por ela.
	 */
	@Transactional
	public boolean cancelarSemPagamento(Long id, String sessaoEncerrada) {
		Assinatura assinatura = travar(id);
		if (assinatura.getAssinaturaStripeId() != null
				|| !Objects.equals(assinatura.getSessaoStripeId(), sessaoEncerrada)) {
			return false;
		}
		assinatura.cancelar();
		return true;
	}

	private Assinatura travar(Long id) {
		return assinaturaRepository.buscarParaAlterar(id)
				.orElseThrow(() -> new AssinaturaNaoEncontradaException(id));
	}

}
