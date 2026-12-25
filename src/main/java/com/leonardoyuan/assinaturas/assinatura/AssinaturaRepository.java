package com.leonardoyuan.assinaturas.assinatura;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Long> {

	/** Trava a linha até o fim da transação, para uma alteração não apagar outra feita ao mesmo tempo. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Assinatura a where a.id = :id")
	Optional<Assinatura> buscarParaAlterar(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Assinatura a where a.sessaoStripeId = :sessaoStripeId")
	Optional<Assinatura> buscarPelaSessaoParaAlterar(String sessaoStripeId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Assinatura a where a.assinaturaStripeId = :assinaturaStripeId")
	Optional<Assinatura> buscarPelaAssinaturaStripeParaAlterar(String assinaturaStripeId);

	boolean existsByAssinaturaStripeId(String assinaturaStripeId);

}
