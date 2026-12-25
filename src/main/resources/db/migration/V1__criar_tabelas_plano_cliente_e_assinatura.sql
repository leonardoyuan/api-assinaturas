CREATE TABLE plano (
    id        BIGSERIAL      PRIMARY KEY,
    nome      VARCHAR(120)   NOT NULL,
    preco     NUMERIC(10, 2) NOT NULL,
    criado_em TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT ck_plano_preco_positivo CHECK (preco > 0)
);

CREATE TABLE cliente (
    id        BIGSERIAL    PRIMARY KEY,
    nome      VARCHAR(120) NOT NULL,
    email     VARCHAR(254) NOT NULL,
    criado_em TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uk_cliente_email UNIQUE (email)
);

CREATE TABLE assinatura (
    id         BIGSERIAL   PRIMARY KEY,
    cliente_id BIGINT      NOT NULL,
    plano_id   BIGINT      NOT NULL,
    status     VARCHAR(20) NOT NULL,
    criado_em  TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT fk_assinatura_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id),
    CONSTRAINT fk_assinatura_plano FOREIGN KEY (plano_id) REFERENCES plano (id)
);

-- Cada cliente só pode ter uma assinatura aberta. As canceladas não contam,
-- então ele pode assinar de novo depois de cancelar.
CREATE UNIQUE INDEX uk_assinatura_aberta_por_cliente
    ON assinatura (cliente_id)
    WHERE status <> 'CANCELADA';
