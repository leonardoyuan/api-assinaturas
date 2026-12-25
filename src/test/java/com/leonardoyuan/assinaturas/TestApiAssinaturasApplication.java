package com.leonardoyuan.assinaturas;

import org.springframework.boot.SpringApplication;

public class TestApiAssinaturasApplication {

	public static void main(String[] args) {
		SpringApplication.from(ApiAssinaturasApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
