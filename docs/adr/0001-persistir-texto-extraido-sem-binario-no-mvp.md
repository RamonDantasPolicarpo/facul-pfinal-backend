# Persistir apenas texto extraído e metadados no PostgreSQL (sem binário no MVP)

Para o MVP, decidimos armazenar no PostgreSQL apenas o texto extraído e os metadados do **Documento** (`nomeArquivoOriginal`, `tipoArquivo`, `conteudoExtraido`, `resumo`, `tags`, `statusAnalise`), sem persistir os bytes do arquivo original em banco (`bytea`) nem em disco/bucket.

## Considered Options

- **Armazenar `bytea`/LOB no PostgreSQL**: rejeitado por inflar o banco, degradar backups/consultas e não agregar valor imediato à busca textual e catalogação.
- **Object Storage / Bucket (ex: MinIO no Docker ou Supabase Storage)**: abordagem padrão para produção (o bucket guarda o binário e o banco guarda apenas a `objectKey`/URL + metadados), adiada para pós-MVP para evitar mais um serviço de infraestrutura e configuração de volumes/assinatura de URLs em prazo curto.

## Consequences

- O sistema fica mais leve, simples de subir via Docker Compose e rápido para implementar e testar.
- Não será possível fazer download do PDF/imagem original após o envio nesta versão; caso evolua para guardar originais, basta adicionar um campo `object_key` no banco e plugar um bucket S3-compatível (como MinIO).
