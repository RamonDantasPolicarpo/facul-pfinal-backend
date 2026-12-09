# IA escolhe categoria existente ou apenas sugere uma nova sem criar no banco

Durante a análise de um **Documento**, a IA local recebe a lista de **Categorias** do **Usuário** e deve associar a mais adequada; caso nenhuma sirva bem, ela preenche o campo `categoriaSugerida` em texto livre, sem inserir uma nova linha na tabela de categorias automaticamente.

## Considered Options

- **Permitir que a IA crie novas categorias direto no banco**: rejeitado porque modelos leves podem gerar variações/duplicatas ("Financeiro", "Finanças", "Contas") e poluir o CRUD de categorias do usuário.

## Consequences

- Mantém o catálogo de **Categorias** limpo e sob controle do **Usuário** (regra de negócio clara e testável para o BRD/ERS).
- O **Usuário** pode aceitar a sugestão criando a categoria pelo CRUD ou reclassificar o **Documento** manualmente.
