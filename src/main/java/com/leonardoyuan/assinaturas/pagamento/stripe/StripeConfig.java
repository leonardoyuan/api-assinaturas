package com.leonardoyuan.assinaturas.pagamento.stripe;

import com.stripe.StripeClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class StripeConfig {

	@Bean
	StripeClient stripeClient(StripeProperties properties) {
		return StripeClient.builder()
				.setApiKey(properties.chaveSecreta())
				.setApiBase(properties.url())
				.setConnectTimeout(5_000)
				.setReadTimeout(20_000)
				.setMaxNetworkRetries(2)
				.build();
	}

}
