-- ID da página de pagamento criada no Stripe (cs_...)
ALTER TABLE assinatura ADD COLUMN sessao_stripe_id VARCHAR(255);

ALTER TABLE assinatura ADD CONSTRAINT uk_assinatura_sessao_stripe UNIQUE (sessao_stripe_id);
