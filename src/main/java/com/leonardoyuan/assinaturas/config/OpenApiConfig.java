package com.leonardoyuan.assinaturas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI openApi() {
		return new OpenAPI().info(new Info()
				.title("API Assinaturas")
				.version("v1")
				.description("Assinaturas mensais com pagamento pelo Stripe, em modo de teste."));
	}

}
