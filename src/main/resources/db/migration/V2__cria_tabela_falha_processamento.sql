CREATE TABLE falha_processamento (
    id              UUID        PRIMARY KEY,
    topico_original TEXT        NOT NULL,
    chave           TEXT,
    payload         TEXT        NOT NULL,
    motivo          TEXT,
    status          TEXT        NOT NULL CHECK (status IN ('PENDENTE', 'REPROCESSADA')),
    criado_em       TIMESTAMPTZ NOT NULL,
    reprocessado_em TIMESTAMPTZ
);

CREATE INDEX idx_falha_processamento_pendente ON falha_processamento (criado_em) WHERE status = 'PENDENTE';
