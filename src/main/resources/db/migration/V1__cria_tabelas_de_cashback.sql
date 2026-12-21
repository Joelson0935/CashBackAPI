CREATE TABLE carteira (
    conta_id      UUID           PRIMARY KEY,
    saldo         NUMERIC(19, 2) NOT NULL CHECK (saldo >= 0),
    atualizado_em TIMESTAMPTZ    NOT NULL
);

CREATE TABLE lancamento_cashback (
    id              UUID           PRIMARY KEY,
    event_id        UUID           NOT NULL UNIQUE,
    pagamento_id    UUID           NOT NULL,
    conta_id        UUID           NOT NULL,
    valor_pagamento NUMERIC(19, 2) NOT NULL CHECK (valor_pagamento > 0),
    valor_cashback  NUMERIC(19, 2) NOT NULL CHECK (valor_cashback >= 0),
    criado_em       TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_lancamento_cashback_conta ON lancamento_cashback (conta_id);
