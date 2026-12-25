package com.leonardoyuan.assinaturas.plano;

import java.math.BigDecimal;
import java.time.Instant;

public record PlanoResponse(Long id, String nome, BigDecimal preco, Instant criadoEm) {

	public static PlanoResponse de(Plano plano) {
		return new PlanoResponse(plano.getId(), plano.getNome(), plano.getPreco(), plano.getCriadoEm());
	}

}
