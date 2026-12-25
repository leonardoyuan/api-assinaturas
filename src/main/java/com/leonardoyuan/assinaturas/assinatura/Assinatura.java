package com.leonardoyuan.assinaturas.assinatura;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Assinatura {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long clienteId;

	private Long planoId;

	@Enumerated(EnumType.STRING)
	private StatusAssinatura status;

	/** Página de pagamento no Stripe. Fica vazio até o cliente pedir para pagar. */
	private String sessaoStripeId;

	/** Assinatura criada no Stripe. Fica vazio até o pagamento ser confirmado. */
	private String assinaturaStripeId;

	/** Hora da última consulta ao Stripe usada nesta assinatura. */
	private Instant sincronizadaEm;

	@Column(updatable = false)
	private Instant criadoEm;

	public Assinatura(Long clienteId, Long planoId) {
		this.clienteId = clienteId;
		this.planoId = planoId;
		this.status = StatusAssinatura.PENDENTE;
		this.criadoEm = Instant.now();
	}

	void registrarSessao(String sessaoStripeId) {
		this.sessaoStripeId = sessaoStripeId;
	}

	/** Guarda qual é a assinatura no Stripe. O status só muda depois, em atualizarStatus. */
	void vincular(String assinaturaStripeId) {
		if (this.assinaturaStripeId == null) {
			this.assinaturaStripeId = assinaturaStripeId;
		}
	}

	/**
	 * Devolve false se o status não mudou. Uma assinatura cancelada não volta mais.
	 *
	 * @param consultadoEm hora em que a pergunta foi feita ao Stripe. Se duas respostas se cruzarem,
	 *                     vale a da pergunta mais recente.
	 */
	boolean atualizarStatus(StatusAssinatura novo, Instant consultadoEm) {
		boolean respostaAntiga = sincronizadaEm != null && consultadoEm.isBefore(sincronizadaEm);
		if (status == StatusAssinatura.CANCELADA || (respostaAntiga && novo != StatusAssinatura.CANCELADA)) {
			return false;
		}
		boolean mudou = status != novo;
		this.status = novo;
		this.sincronizadaEm = consultadoEm;
		return mudou;
	}

	void cancelar() {
		this.status = StatusAssinatura.CANCELADA;
	}

}
