-- ID da assinatura no Stripe (sub_...), que só existe depois do pagamento
ALTER TABLE assinatura ADD COLUMN assinatura_stripe_id VARCHAR(255);

ALTER TABLE assinatura ADD CONSTRAINT uk_assinatura_assinatura_stripe UNIQUE (assinatura_stripe_id);
