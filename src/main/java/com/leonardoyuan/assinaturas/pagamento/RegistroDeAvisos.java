package com.leonardoyuan.assinaturas.pagamento;

import com.leonardoyuan.assinaturas.assinatura.AssinaturaService;
import com.leonardoyuan.assinaturas.assinatura.StatusAssinatura;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Lembra quais avisos já foram tratados, para um aviso repetido não contar duas vezes. */
@Component
@RequiredArgsConstructor
public class RegistroDeAvisos {

	private final JdbcClient jdbcClient;
	private final AssinaturaService assinaturaService;

	public boolean jaProcessado(String avisoId) {
		return jdbcClient.sql("SELECT EXISTS (SELECT 1 FROM aviso_processado WHERE id = ?)")
				.param(avisoId)
				.query(Boolean.class)
				.single();
	}

	/**
	 * Guarda o aviso e muda a assinatura na mesma transação: ou salva os dois, ou nenhum.
	 * Se falhar no meio, o Stripe manda o aviso de novo e ele é tratado do zero.
	 *
	 * @return false se o aviso era repetido ou se nada mudou
	 */
	@Transactional
	public boolean aplicar(String avisoId, String assinaturaStripeId, StatusAssinatura status, Instant consultadoEm) {
		// Se o mesmo aviso chegar duas vezes ao mesmo tempo, o banco só deixa um passar
		int novos = jdbcClient.sql("INSERT INTO aviso_processado (id) VALUES (?) ON CONFLICT (id) DO NOTHING")
				.param(avisoId)
				.update();
		return novos == 1 && assinaturaService.atualizarStatus(assinaturaStripeId, status, consultadoEm);
	}

}
