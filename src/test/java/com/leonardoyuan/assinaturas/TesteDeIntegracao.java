package com.leonardoyuan.assinaturas;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Sobe a aplicação inteira com um Postgres real e sem as chaves: nunca chama o Stripe de verdade. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {"stripe.chave-secreta=", "stripe.segredo-do-webhook="})
@Import(TestcontainersConfiguration.class)
public @interface TesteDeIntegracao {
}
