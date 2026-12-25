package com.leonardoyuan.assinaturas.pagamento.stripe;

/** O aviso não veio do Stripe, foi alterado no caminho ou é antigo demais. */
public class AvisoInvalidoException extends RuntimeException {

	public AvisoInvalidoException(String motivo) {
		super(motivo);
	}

}
