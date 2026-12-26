CREATE TABLE evento (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome      VARCHAR(150) NOT NULL,
    local     VARCHAR(150) NOT NULL,
    data_hora TIMESTAMP    NOT NULL
);

CREATE TABLE lote (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    evento_id             BIGINT      NOT NULL REFERENCES evento (id),
    codigo                VARCHAR(40) NOT NULL UNIQUE,
    fim_vendas            TIMESTAMP   NOT NULL,
    quantidade_total      INTEGER     NOT NULL CHECK (quantidade_total > 0),
    quantidade_disponivel INTEGER     NOT NULL CHECK (quantidade_disponivel >= 0),
    CHECK (quantidade_disponivel <= quantidade_total)
);

CREATE INDEX idx_lote_evento ON lote (evento_id);

CREATE TABLE ingresso (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo             UUID         NOT NULL UNIQUE,
    lote_id            BIGINT       NOT NULL REFERENCES lote (id),
    nome_participante  VARCHAR(150) NOT NULL,
    email_participante VARCHAR(150) NOT NULL,
    comprado_em        TIMESTAMP    NOT NULL,
    UNIQUE (lote_id, email_participante)
);
