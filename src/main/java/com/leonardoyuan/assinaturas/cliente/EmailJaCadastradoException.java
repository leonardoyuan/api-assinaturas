package com.leonardoyuan.assinaturas.cliente;

public class EmailJaCadastradoException extends RuntimeException {

	public EmailJaCadastradoException(Throwable causa) {
		super("Já existe um cliente com esse e-mail", causa);
	}

}
