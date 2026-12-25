package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.Assinatura;
import com.leonardoyuan.assinaturas.assinatura.AssinaturaService;
import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import com.leonardoyuan.assinaturas.cliente.Cliente;
import com.leonardoyuan.assinaturas.cliente.ClienteService;
import com.leonardoyuan.assinaturas.plano.Plano;
import com.leonardoyuan.assinaturas.plano.PlanoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PagamentoService {

	private final AssinaturaService assinaturaService;
	private final ClienteService clienteService;
	private final PlanoService planoService;
	private final GatewayDePagamento gateway;

	/** Sem @Transactional de propósito: a conexão com o banco não fica presa esperando o Stripe responder. */
	public String gerarLink(Long assinaturaId) {
		Assinatura assinatura = assinaturaService.buscar(assinaturaId);
		if (assinatura.getStatus() != StatusAssinatura.PENDENTE) {
			throw new PagamentoNaoPermitidoException(
					"A assinatura %d está %s e não pode ser paga".formatted(assinaturaId, assinatura.getStatus()));
		}

		if (assinatura.getSessaoStripeId() != null) {
			SessaoDePagamento anterior = gateway.buscarSessao(assinatura.getSessaoStripeId());
			switch (anterior.status()) {
				case ABERTA -> {
					return anterior.url();
				}
				case CONCLUIDA -> throw new PagamentoNaoPermitidoException(
						"O pagamento da assinatura %d já foi enviado e está sendo confirmado".formatted(assinaturaId));
				case EXPIRADA -> {
					// O link venceu sem ser pago: cria outro logo abaixo
				}
			}
		}

		SessaoDePagamento nova = gateway.criarSessao(montarPedido(assinatura));
		assinaturaService.registrarSessao(assinaturaId, nova.id());
		return nova.url();
	}

	/** O aviso só diz qual página mudou. Se ela foi paga mesmo, quem responde é o Stripe. */
	public void confirmarPagamento(String sessaoId) {
		SessaoDePagamento sessao = gateway.buscarSessao(sessaoId);
		if (!sessao.paga()) {
			log.info("Página {} ainda não foi paga", sessaoId);
			return;
		}
		boolean ativou = assinaturaService.ativar(sessaoId, sessao.assinaturaStripeId());
		if (ativou) {
			log.info("Página {} paga: assinatura ativada", sessaoId);
		} else {
			log.info("Página {} paga, mas nenhuma assinatura estava esperando", sessaoId);
		}
	}

	private PedidoDePagamento montarPedido(Assinatura assinatura) {
		Cliente cliente = clienteService.buscar(assinatura.getClienteId());
		Plano plano = planoService.buscar(assinatura.getPlanoId());
		return new PedidoDePagamento(
				assinatura.getId(), cliente.getEmail(), plano.getNome(), plano.getPreco(), chaveUnica(assinatura));
	}

	/** Dois cliques ao mesmo tempo geram a mesma chave. Ela só muda quando o link anterior vence. */
	private static String chaveUnica(Assinatura assinatura) {
		String anterior = assinatura.getSessaoStripeId() == null ? "primeira" : assinatura.getSessaoStripeId();
		return "assinatura-%d-%d-%s".formatted(
				assinatura.getId(), assinatura.getCriadoEm().toEpochMilli(), anterior);
	}

}
