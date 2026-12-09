# Archive — Catalogador Inteligente de Documentos com IA Local

O **Archive** é uma API REST em **Java 21 + Spring Boot** com painel web integrado para recebimento, extração híbrida de texto (PDFBox + Tesseract OCR), análise inteligente via **IA local (Ollama)** e catalogação de **Documentos** com isolamento estrito por **Usuário**.

> Projeto final da disciplina de **Desenvolvimento Back-End** (4º Semestre — CEUB).

---

## Sumário

- [Visão Geral e Problema](#visão-geral-e-problema)
- [Arquitetura e Stack](#arquitetura-e-stack)
- [Regras de Domínio Principais](#regras-de-domínio-principais)
- [Documentação do Projeto](#documentação-do-projeto)
- [Como Executar](#como-executar)
- [Roteiro de Demonstração](#roteiro-de-demonstração)
- [Principais Endpoints](#principais-endpoints)

---

## Visão Geral e Problema

Organizar documentos variados (comprovantes, contratos, materiais acadêmicos, anotações e imagens escaneadas) manualmente exige tempo para ler, resumir, categorizar e etiquetar cada item. O **Archive** automatiza esse fluxo mantendo **100% do processamento em infraestrutura local** (sem envio de documentos sensíveis para nuvem e sem dependência de API Keys pagas), além de oferecer contingência automática (`PENDENTE_IA`) caso o serviço de IA esteja indisponível.

---

## Arquitetura e Stack

| Camada | Tecnologia |
| :--- | :--- |
| **Linguagem / Framework** | Java 21 + Spring Boot 4 + Spring Security (JWT) |
| **Banco de Dados & Migrations** | PostgreSQL 16 (Docker) + Spring Data JPA / Hibernate + Flyway |
| **Extração de Texto / OCR** | Apache PDFBox (`.pdf` selecionável) + Tesseract OCR (`por`/`eng`, até 5 páginas em PDFs escaneados/imagens) |
| **IA Local** | Ollama em container Docker (`POST /api/generate`, modelo configurável via `OLLAMA_MODEL`) |
| **Documentação da API** | Springdoc OpenAPI (Swagger UI) |
| **Front-end Demo** | HTML + CSS + JS puro em `src/main/resources/static/` |
| **Testes** | JUnit 5 + `MockMvc` (com Spring Security ativo e stub na fronteira `AnalisadorDocumentoIA`) |

---

## Regras de Domínio Principais

- **Isolamento por Usuário (RN01):** Cada **Usuário** acessa, edita, reanalisa e exclui apenas os próprios **Documentos** e suas **Categorias Personalizadas**.
- **Categorias Padrão Globais (RN02):** Existem 6 **Categorias Padrão** globais e inalteráveis (`Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`), garantindo opções válidas para a IA e fallback.
- **Sugestão de Categoria (RN03):** A IA escolhe uma **Categoria** existente; **somente** quando nenhuma se adequar, preenche `categoriaSugerida` (vinculando a `Outros`) sem criar categoria no banco automaticamente.
- **Fallback Gracioso (RN04):** Se o Ollama estiver offline/lento, o **Documento** é salvo com `Status de Análise = PENDENTE_IA`, categoria `Outros` e resumo provisório, podendo ser reanalisado depois.
- **Entrada Unificada e OCR (RN05):** `POST /api/documentos` (`multipart/form-data`, até **25 MB**) aceita `arquivo` (`.txt`, `.pdf`, `.png`, `.jpg`) e/ou `texto` (conteúdo direto ou orientação adicional para a IA).
- **Sem Binário no MVP (RN06):** Apenas o texto extraído e os metadados são persistidos no PostgreSQL (ADR-0001).
- **Exclusão Segura de Categoria (RN07):** Excluir uma **Categoria Personalizada** com **Documentos** vinculados retorna `409 Conflict`.

---

## Documentação do Projeto

- [GLOSSARY.md](./GLOSSARY.md) — Vocabulário canônico do domínio
- [docs/contexto-projeto.md](./docs/contexto-projeto.md) — Stack, regras candidatas e otimizações para CPU
- [docs/brd.md](./docs/brd.md) — Documento de Requisitos de Negócio (BRD)
- [docs/ers.md](./docs/ers.md) — Especificação de Requisitos de Software (ERS/SRS)
- [docs/diagramas.md](./docs/diagramas.md) — Diagramas de Casos de Uso, DER, Classes e Sequência
- [docs/adr/](./docs/adr/) — Architecture Decision Records (ADRs 0001–0004)
- [docs/evidencias.md](./docs/evidencias.md) — Documento de Evidências (planejamento, execução, testes e prints)
- [docs/postman/archive-collection.json](./docs/postman/archive-collection.json) — Coleção Postman v2.1 pronta para importar
- [CLAUDE.md](./CLAUDE.md) — Convenções de execução, Git e setup das skills

---

## Como Executar

### Pré-requisitos
- Docker + Docker Compose
- *(Opcional)* JDK 21 para rodar os testes fora do Docker — sem JDK, veja o passo 4
- ~4 GB de RAM livres para o Docker (PostgreSQL + Ollama com `qwen2.5:1.5b` + API)

### 1. Subir o ambiente completo (API + PostgreSQL + Ollama)
```bash
docker compose up --build -d
```
Aguarde os 3 containers (`archive-postgres`, `archive-ollama`, `archive-api`) aparecerem em `docker compose ps`. O primeiro build baixa as imagens e dependências Maven e pode levar vários minutos.

> **Porta 5432 ocupada?** Se já existe um PostgreSQL instalado na máquina, remova o mapeamento `ports` do serviço `postgres` (a API acessa o banco pela rede interna do Docker e não precisa dessa porta no host).

### 2. Baixar o modelo de IA local no container Ollama (apenas na primeira vez)
```bash
docker exec -it archive-ollama ollama pull qwen2.5:1.5b
```
*(Em máquinas com mais RAM, é possível usar `llama3.2:3b` ajustando `OLLAMA_MODEL`.)*

> **Antes de apresentar:** a primeira análise carrega o modelo na memória (pode levar ~2 min em CPU). Aqueça com `docker exec archive-ollama ollama run qwen2.5:1.5b "ok"` e, em máquinas modestas, suba com `OLLAMA_TIMEOUT_SECONDS=120` para evitar fallback `PENDENTE_IA` por timeout.

### 3. Acessar a aplicação
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Painel Web:** `http://localhost:8080/` — Login/Cadastro, envio de Documentos, filtros, Categorias, edição, "Aceitar sugestão" e "Reanalisar"
- **Postman:** importe [docs/postman/archive-collection.json](./docs/postman/archive-collection.json) (o Login já salva o JWT automaticamente).

### 4. Executar os testes automatizados
A suíte (12 casos: autenticação, Categorias, Documentos, IA com fallback, extração/OCR e painel web) usa banco em memória e stub da IA — não precisa do Docker Compose rodando.

No Windows (com JDK 21):
```powershell
.\mvnw.cmd test
```
No Linux/macOS:
```bash
./mvnw test
```
Sem JDK 21 instalado, rode dentro de um container Maven:
```bash
docker run --rm -v "$(pwd):/app" -v archive-m2:/root/.m2 -w /app maven:3.9-eclipse-temurin-21 mvn -B test
```
*(No Git Bash do Windows, prefixe com `MSYS_NO_PATHCONV=1`.)*

### 5. Inspecionar o banco PostgreSQL (opcional)
```bash
docker exec -it archive-postgres psql -U postgres -d archive
```

### Variáveis de Ambiente Principais
| Variável | Descrição | Padrão sugerido |
| :--- | :--- | :--- |
| `POSTGRES_USER` | Usuário do PostgreSQL | `postgres` |
| `POSTGRES_PASSWORD` | Senha do PostgreSQL | `postgres` |
| `JWT_SECRET` | Chave de assinatura dos tokens JWT | *(definir no ambiente)* |
| `OLLAMA_BASE_URL` | URL do serviço Ollama | `http://ollama:11434` |
| `OLLAMA_MODEL` | Modelo local usado na análise | `qwen2.5:1.5b` |
| `OLLAMA_TIMEOUT_SECONDS` | Tempo máximo de espera pela IA antes do fallback `PENDENTE_IA` | `30` |
| `JWT_EXPIRATION_SECONDS` | Validade do token JWT | `3600` |

As variáveis podem ser definidas num arquivo `.env` na raiz (lido automaticamente pelo Docker Compose).

---

## Roteiro de Demonstração

1. Abra `http://localhost:8080/`, crie uma conta em **Cadastro** e entre.
2. Em **Categorias**, crie uma **Categoria Personalizada** (ex.: `Saúde`).
3. Em **Enviar Documento**: cole um texto, depois envie um `.pdf` e uma imagem `.png`/`.jpg` (OCR). O **Documento** volta com resumo, tags e **Categoria** escolhida pela IA (`ANALISADO`).
4. Use os filtros por **Categoria**, **Status de Análise** e a busca textual na listagem.
5. **Fallback:** `docker stop archive-ollama`, envie outro Documento → ele fica `PENDENTE_IA` com categoria `Outros`. `docker start archive-ollama` e clique em **Reanalisar**.
6. Quando houver **Categoria Sugerida**, clique em **Aceitar sugestão** — a Categoria Personalizada é criada e vinculada.
7. Edite manualmente título/resumo/tags → o Documento passa a `REVISADO`.
8. Mostre o mesmo fluxo no **Swagger UI** (`/swagger-ui.html`, botão *Authorize* com o JWT).

---

## Principais Endpoints

- `POST /auth/register` e `POST /auth/login` — Cadastro e autenticação JWT (públicos)
- `GET/POST/PUT/DELETE /api/categorias` — Gestão de Categorias (globais + personalizadas)
- `POST /api/documentos` — Envio unificado (`multipart/form-data`: `arquivo` e/ou `texto`)
- `GET /api/documentos` — Listagem paginada com filtros (`categoriaId`, `statusAnalise`, `q`)
- `GET/PUT/DELETE /api/documentos/{id}` — Detalhe, edição manual (`REVISADO`) e exclusão
- `POST /api/documentos/{id}/analisar` — Reanálise sob demanda pela IA local
- `POST /api/documentos/{id}/aceitar-sugestao` — Cria e vincula a `Categoria Sugerida`
