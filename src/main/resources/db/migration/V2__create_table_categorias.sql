CREATE TABLE categorias (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    padrao BOOLEAN NOT NULL DEFAULT FALSE,
    usuario_id BIGINT NULL REFERENCES users(id) ON DELETE CASCADE
);

INSERT INTO categorias (nome, padrao, usuario_id) VALUES
    ('Financeiro', TRUE, NULL),
    ('Acadêmico', TRUE, NULL),
    ('Contrato', TRUE, NULL),
    ('Pessoal', TRUE, NULL),
    ('Técnico', TRUE, NULL),
    ('Outros', TRUE, NULL);
