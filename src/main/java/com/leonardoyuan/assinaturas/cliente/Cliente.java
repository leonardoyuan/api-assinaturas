package com.leonardoyuan.assinaturas.cliente;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Locale;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Cliente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String nome;

	private String email;

	@Column(updatable = false)
	private Instant criadoEm;

	public Cliente(String nome, String email) {
		this.nome = nome;
		// Tudo minúsculo, para Maria@exemplo.com e maria@exemplo.com serem o mesmo e-mail
		this.email = email.toLowerCase(Locale.ROOT);
		this.criadoEm = Instant.now();
	}

}
