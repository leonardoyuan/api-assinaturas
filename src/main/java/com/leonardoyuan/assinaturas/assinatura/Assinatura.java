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

	/** Devolve false se não estava esperando pagamento. Assim, um aviso repetido não muda nada. */
	boolean ativar(String assinaturaStripeId) {
		if (status != StatusAssinatura.PENDENTE) {
			return false;
		}
		this.status = StatusAssinatura.ATIVA;
		this.assinaturaStripeId = assinaturaStripeId;
		return true;
	}

}
