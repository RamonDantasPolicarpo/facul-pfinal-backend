# Contexto do Projeto — Archive (Catalogador Inteligente de Documentos com IA Local)

> **Status:** Alinhamento concluído com a dupla — pronto para setup do issue tracker e geração dos tickets.  
> **Nome do projeto:** **Archive**

---

## 1. Stack e Arquitetura Planejada

- **Linguagem / Framework:** Java 21 + Spring Boot (partindo da base de autenticação/JWT/Flyway do repositório `estudo-spring-security`).
- **Banco de Dados & ORM:** PostgreSQL 16 em container Docker + Spring Data JPA / Hibernate + Flyway migrations.
- **Autenticação:** Spring Security + JWT (`login` e `register` públicos; demais rotas protegidas; isolamento estrito por `usuario_id`).
- **Extração de Texto / Digitalização:**
  - `.txt` / texto direto: leitura direta UTF-8.
  - `.pdf` com texto selecionável: **Apache PDFBox** (`PDFTextStripper`).
  - `.png` / `.jpg` e **PDFs escaneados/comprimidos** (quando PDFBox retorna texto vazio/curto): renderização via `PDFRenderer` + **Tesseract OCR** (`tesseract-ocr` + `tesseract-ocr-por`).
- **IA Local:** **Ollama** rodando em container isolado no `docker-compose.yml` (`POST /api/generate` com *Structured Outputs* JSON Schema via `RestClient`).
- **Documentação API:** Springdoc OpenAPI (Swagger UI).
- **Tratamento de Erros:** `@RestControllerAdvice` global com exceções de domínio e respostas padronizadas.
- **Front-end (Demo):** HTML + CSS + JS puro servido em `src/main/resources/static/` (tela de login/cadastro + painel CRUD + upload/reanálise).
- **Testes:** Mínimo de 5+ casos automatizados (unitários + `MockMvc`).

---

## 2. Regras de Negócio Candidatas (base para BRD e ERS)

- **RN01 — Isolamento por Usuário:** Cada `Usuario` só pode visualizar, editar, reanalisar e excluir os próprios `Documentos` e suas `Categorias Personalizadas` (tentativa de acesso a recurso de outro usuário retorna `404` ou `403`).
- **RN02 — Categorias Padrão Globais e Inalteráveis:** O sistema possui 6 categorias padrão globais (`Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`) visíveis para todos os usuários, que **não podem ser editadas nem excluídas**, garantindo opções mínimas para a IA e fallback. Além delas, cada `Usuario` pode criar suas próprias `Categorias Personalizadas`.
- **RN03 — Sugestão vs. Criação de Categoria pela IA:** A IA local recebe todas as categorias disponíveis (globais + personalizadas do usuário) e deve associar uma existente; **somente se nenhuma se adequar**, preenche `categoriaSugerida` sem criar registro novo automaticamente no banco. O usuário pode aceitar via `POST /api/documentos/{id}/aceitar-sugestao`.
- **RN04 — Contingência / Fallback de IA:** Se o container Ollama estiver offline, lento ou retornar erro, o sistema **não falha** o cadastro: salva o `Documento` com `statusAnalise = PENDENTE_IA`, categoria padrão (`Outros`) e resumo provisório (trecho inicial do texto), permitindo reanálise posterior (`POST /api/documentos/{id}/analisar`). Edições manuais no documento alteram `statusAnalise` para `REVISADO`.
- **RN05 — Extração Híbrida e Entrada Unificada:** Endpoint único `POST /api/documentos` (`multipart/form-data`, limite **25 MB**) aceita `arquivo` (`.txt`, `.pdf`, `.png`, `.jpg`) e/ou `texto` (conteúdo direto ou orientação extra para a IA). PDFs sem camada de texto acionam automaticamente o pipeline de OCR via Tesseract limitado às **5 primeiras páginas**.
- **RN06 — Persistência Sem Binário:** No MVP, apenas o texto extraído e os metadados são persistidos no PostgreSQL (sem armazenar o arquivo binário).
- **RN07 — Proteção contra Exclusão de Categoria em Uso:** Excluir uma `Categoria Personalizada` que possua qualquer `Documento` vinculado é bloqueado por padrão (`409 Conflict`).

---

## 3. Otimização e Desempenho (PCs sem GPU Dedicada)

- **Peso estimado sem GPU (100% CPU):**
  - `qwen2.5:1.5b` (~1 GB download) ou `llama3.2:1b` (~0,8 GB): rodam confortavelmente em PCs com **8 GB de RAM** (consumo típico de ~1,5–2,5 GB para o modelo + contexto), respondendo em poucos segundos.
  - `llama3.2:3b` (~2 GB download, ~3,5–4 GB de RAM em execução): entrega JSON mais consistente que modelos `1B`, mas é mais pesado na CPU. Como o modelo será configurável via `OLLAMA_MODEL`, dá para usar `qwen2.5:1.5b` ou `llama3.2:1b` em PCs mais modestos e `llama3.2:3b` em máquinas com mais folga.
- **Boas práticas para manter leve:**
  1. Configurar `num_ctx: 2048` (em vez de 8192) na chamada ao Ollama para reduzir drasticamente o uso de RAM.
  2. Truncar o texto enviado ao prompt (ex: primeiros 3.000–4.000 caracteres) — suficiente para resumir e classificar.
  3. Usar `stream: false` + JSON Schema simples e plano (sem objetos aninhados profundos).
  4. Limitar OCR de PDFs escaneados às primeiras 3–5 páginas e DPI moderado (150–200 DPI).
  5. Manter timeout curto configurado no `RestClient` para acionar o fallback rapidamente se o hardware estiver sobrecarregado.

---

## 4. Evolução Futura / Melhorias Registradas (Pós-MVP)

- **Provedor de IA em Nuvem Opcional (Groq / Gemini):** Manter a camada de análise de IA atrás de uma interface/porta no código para, no futuro (ou para PCs muito lentos que não queiram rodar Ollama local), permitir configurar opcionalmente uma API Key do **Groq** ou **Google Gemini (AI Studio)** sem alterar as regras de negócio.
- **Armazenamento de Binários (Object Storage / MinIO):** Evoluir a persistência para guardar arquivos originais em bucket S3-compatível mantendo apenas `object_key` no PostgreSQL (conforme ADR-0001).
