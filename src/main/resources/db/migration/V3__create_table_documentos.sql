CREATE TABLE documentos (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    categoria_id BIGINT NOT NULL REFERENCES categorias(id),
    titulo VARCHAR(200) NOT NULL,
    nome_arquivo_original VARCHAR(255),
    tipo_entrada VARCHAR(30) NOT NULL,
    conteudo_extraido TEXT NOT NULL,
    resumo TEXT,
    categoria_sugerida VARCHAR(100),
    tags VARCHAR(500),
    status_analise VARCHAR(30) NOT NULL,
    criado_em TIMESTAMP NOT NULL,
    atualizado_em TIMESTAMP NOT NULL
);
