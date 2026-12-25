package com.leonardoyuan.assinaturas.pagamento;

/**
 * Aviso de que algo mudou na empresa de pagamento.
 *
 * @param id       o mesmo aviso pode chegar mais de uma vez, sempre com o mesmo ID
 * @param objetoId ID do que mudou: a página de pagamento ou a assinatura, conforme o assunto
 */
public record Aviso(String id, Assunto assunto, String objetoId) {

	public enum Assunto {
		PAGINA_DE_PAGAMENTO, ASSINATURA
	}

}
