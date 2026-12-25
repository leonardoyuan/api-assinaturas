-- Avisos do Stripe que já foram tratados. A chave primária impede tratar o mesmo duas vezes.
CREATE TABLE aviso_processado (
    id            VARCHAR(255) PRIMARY KEY,
    processado_em TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Hora da última consulta ao Stripe. Uma resposta mais antiga não substitui uma mais nova.
ALTER TABLE assinatura ADD COLUMN sincronizada_em TIMESTAMPTZ;
