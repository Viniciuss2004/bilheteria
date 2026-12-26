-- Usuários de demonstração. Ficam fora de db/migration de propósito:
-- num ambiente real, basta tirar db/demo de spring.flyway.locations.
-- Senha dos dois: Demo@1234 (guardada só como hash BCrypt)
INSERT INTO usuario (nome, email, senha_hash, perfil) VALUES
    ('Olga Organizadora', 'organizador@exemplo.dev', '$2a$10$PWTB6V84a9PZEH4RAVbZEO6/jHvfrxQ9u9kxeOANulLoLG0C4hCr6', 'ORGANIZADOR'),
    ('Beto Bilheteria',   'bilheteria@exemplo.dev',  '$2a$10$PWTB6V84a9PZEH4RAVbZEO6/jHvfrxQ9u9kxeOANulLoLG0C4hCr6', 'BILHETERIA')
ON CONFLICT (email) DO NOTHING;
