CREATE TABLE usuario (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome       VARCHAR(150) NOT NULL,
    email      VARCHAR(150) NOT NULL UNIQUE,
    senha_hash VARCHAR(100) NOT NULL,   -- BCrypt: nunca a senha em texto
    perfil     VARCHAR(20)  NOT NULL CHECK (perfil IN ('ORGANIZADOR', 'BILHETERIA'))
);
