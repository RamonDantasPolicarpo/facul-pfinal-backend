# Documento de Evidências — Archive

| | |
| :--- | :--- |
| **Projeto** | Archive — Catalogador Inteligente de Documentos com IA Local |
| **Disciplina** | Desenvolvimento Back-End — 4º Semestre — CEUB |
| **Repositório** | https://github.com/RamonDantasPolicarpo/facul-pfinal-backend |
| **Data da validação** | 09/12/2026 |
| **Integrantes** | Ramon Dantas Policarpo · João Gabriel *(a preencher)* |

---

## 1. Planejamento e Cronograma

O trabalho foi organizado em uma Spec (#1) e 8 issues no GitHub, executadas em sequência:

| Issue | Entrega | Concluída em |
| :--- | :--- | :--- |
| #2 | Infraestrutura Docker, configuração base, Swagger e erros globais | 09/12 15:42 |
| #3 | CRUD de Categorias (padrão globais + personalizadas com isolamento) | 09/12 15:57 |
| #4 | CRUD e busca de Documentos (bloqueio 409 na Categoria) | 09/12 16:02 |
| #5 | Extração híbrida de texto (PDFBox + Tesseract OCR) | 09/12 16:07 |
| #6 | Análise com IA local (Ollama), fallback `PENDENTE_IA`, reanálise e aceitar sugestão | 09/12 16:14 |
| #7 | Documentação formal: BRD, ERS e diagramas | 09/12 18:26 |
| #8 | Painel web demo integrado (`static/`) | 09/12 18:26 |
| #9 | Validação end-to-end no Docker, Documento de Evidências e README | 09/12 19:20 |

## 2. Divisão de Tarefas da Dupla

| Integrante | Responsabilidades |
| :--- | :--- |
| *(a preencher pela dupla)* | |
| *(a preencher pela dupla)* | |

---

## 3. Ambiente em Containers

`docker compose up --build -d` sobe os 3 serviços:

```
NAMES              IMAGE                      STATUS                    PORTS
archive-api        facul-pfinal-backend-api   Up 11 minutes             0.0.0.0:8080->8080/tcp
archive-postgres   postgres:16-alpine         Up 26 minutes (healthy)   5432/tcp
archive-ollama     ollama/ollama:latest       Up 5 minutes              0.0.0.0:11434->11434/tcp
```

Na subida, o Flyway aplicou as 3 migrations (`create table user`, `create table categorias`, `create table documentos`).

## 4. Testes Automatizados — 15 casos, todos passando

```
Tests run: 2  -- AuthControllerTest
Tests run: 1  -- CategoriaControllerTest
Tests run: 1  -- DocumentoControllerTest
Tests run: 2  -- DocumentoIaIntegrationTest
Tests run: 2  -- PainelWebTest
Tests run: 3  -- TratamentoErrosTest
Tests run: 1  -- P1SpringSecurityApplicationTests
Tests run: 3  -- ExtratorTextoHibridoTest
Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

## 5. Validação End-to-End (API real + PostgreSQL + Ollama `qwen2.5:1.5b`)

| # | Cenário | Resultado |
| :--- | :--- | :--- |
| 1 | Cadastro de Usuário | `201 Created` |
| 2 | Cadastro com e-mail duplicado | `409 Conflict` |
| 3 | Login com senha errada | `401 Unauthorized` |
| 4 | Login válido (JWT emitido) | `200 OK` |
| 5 | Acesso a `/api/documentos` sem token | `401 Unauthorized` |
| 6 | Listar Categorias (6 Categorias Padrão) | `200 OK` |
| 7 | Criar Categoria Personalizada `Saúde` | `201 Created` |
| 8 | Envio de `.txt` com IA online | `201` · `ANALISADO`, resumo e tags gerados |
| 9 | Envio de `.pdf` (PDFBox) | `201` · `ANALISADO`, Categoria `Contrato`, tags `comprovante, pagamento, energia` |
| 10 | Envio de `.png` com OCR (Tesseract) | `201` · `ANALISADO`, texto "Receita Médica… Dipirona 500mg…" extraído |
| 11 | Envio com `categoriaId` informado | `201` · Categoria do Usuário respeitada |
| 12 | Filtro por Categoria / Status / busca `q=Dipirona` | `200 OK` |
| 13 | Excluir Categoria com Documentos vinculados | `409 Conflict` |
| 14 | Envio de tipo não suportado (`.html`) | `400 Bad Request` |
| 15 | JSON mal formatado / parâmetro inválido | `400 Bad Request` |
| 16 | **Ollama desligado** (`docker stop archive-ollama`) e envio de contrato | `201` · `PENDENTE_IA`, Categoria `Outros`, resumo provisório |
| 17 | Ollama religado e **Reanalisar** | `200` · `ANALISADO`, Categoria `Contrato`, tags `IGP-M, Multa rescisória…` |
| 18 | Edição manual (título, resumo, tags) | `200` · `REVISADO` |
| 19 | Aceitar Categoria Sugerida | Coberto pelo teste `DocumentoIaIntegrationTest` (o modelo 1.5b preferiu Categorias existentes nos envios manuais) |

### Problemas encontrados e corrigidos durante a validação

- **Build do Docker falhava em clones no Windows** (`./mvnw: not found`, exit 127): `mvnw` com CRLF. Corrigido no `.gitattributes` (`mvnw text eol=lf`).
- **Linha de log do Tesseract no texto extraído** (`Estimating resolution as 280`): stderr do OCR descartado.
- **Erros do cliente retornando 500**: JSON mal formatado e parâmetro com tipo inválido agora retornam `400`; método não suportado `405`; erros inesperados passam a ser registrados no log.
- **Primeira análise lenta em CPU**: o carregamento do modelo levou ~2 min; com o timeout padrão (30 s) os primeiros envios caíram no fallback `PENDENTE_IA` (comportamento esperado). Recomendação no README: aquecer o modelo e usar `OLLAMA_TIMEOUT_SECONDS=120` em máquinas modestas.

## 6. Prints

### Painel — Login / Cadastro
![Login](./evidencias/01-painel-login.png)

### Swagger UI
![Swagger](./evidencias/02-swagger-ui.png)

### Painel — Listagem de Documentos e Categorias
![Lista](./evidencias/03-painel-lista.png)

### Painel — Detalhe e Edição Manual (`REVISADO`)
![Detalhe](./evidencias/04-painel-detalhe.png)

### Painel — Filtro por Status de Análise
![Filtro](./evidencias/05-painel-filtro-pendente.png)

---

*Archive — Projeto Final de Desenvolvimento Back-End — CEUB — 2026*
