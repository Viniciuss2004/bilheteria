CREATE TABLE importacao (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome_arquivo VARCHAR(255) NOT NULL,
    status       VARCHAR(20)  NOT NULL CHECK (status IN ('PENDENTE', 'PROCESSANDO', 'CONCLUIDA', 'FALHOU')),
    conteudo     BYTEA        NOT NULL,
    criado_em    TIMESTAMP    NOT NULL
);

-- Uma linha registrada = linha já processada. O UNIQUE impede processar a mesma linha duas vezes
-- e o índice dele (importacao_id, numero) também serve para buscar as linhas de uma importação.
CREATE TABLE importacao_linha (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    importacao_id BIGINT       NOT NULL REFERENCES importacao (id),
    numero        INTEGER      NOT NULL,
    sucesso       BOOLEAN      NOT NULL,
    mensagem      VARCHAR(500),
    UNIQUE (importacao_id, numero)
);
