package com.leonardoyuan.assinaturas.assinatura;

import com.leonardoyuan.assinaturas.cliente.ClienteService;
import com.leonardoyuan.assinaturas.plano.PlanoService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

	@Transactional
	public void registrarSessao(Long id, String sessaoStripeId) {
		assinaturaRepository.buscarParaAlterar(id)
				.orElseThrow(() -> new AssinaturaNaoEncontradaException(id))
				.registrarSessao(sessaoStripeId);
	}

	/** Devolve false se nenhuma assinatura estava esperando esse pagamento. */
	@Transactional
	public boolean ativar(String sessaoStripeId, String assinaturaStripeId) {
		return assinaturaRepository.buscarPelaSessaoParaAlterar(sessaoStripeId)
				.map(assinatura -> assinatura.ativar(assinaturaStripeId))
				.orElse(false);
	}

}
