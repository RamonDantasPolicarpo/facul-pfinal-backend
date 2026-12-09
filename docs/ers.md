# ERS — Especificação de Requisitos de Software (Archive)

> **Projeto:** Archive — Catalogador Inteligente de Documentos com IA Local  
> **Base:** `doc-ers-orientacoes.md`, `docs/brd.md`, `GLOSSARY.md` e Spec #1

---

## 1. Introdução

### 1.1 Objetivo do Documento
Este documento especifica os requisitos funcionais, não funcionais, regras de negócio, modelos e critérios de aceitação do sistema **Archive**, servindo de contrato técnico para desenvolvimento, testes automatizados e validação final.

### 1.2 Escopo do Sistema
O **Archive** é composto por uma API REST em Java 21 + Spring Boot, banco de dados PostgreSQL 16 gerenciado por Flyway, serviço de análise via IA local (Ollama) em container isolado, pipeline de extração híbrida (Apache PDFBox + Tesseract OCR) e painel web estático para demonstração.

### 1.3 Definições e Siglas
Todas as definições canônicas de domínio seguem o [GLOSSARY.md](../GLOSSARY.md):
- **Usuário:** Pessoa autenticada no sistema que envia, consulta, edita e organiza exclusivamente seus **Documentos** e **Categorias Personalizadas**.
- **Documento:** Unidade de conteúdo catalogada pelo **Usuário**, composta pelo texto extraído e pelos metadados (**Resumo**, **Categoria**, **Categoria Sugerida**, **Tags** e **Status de Análise**).
- **Categoria:** Classificação principal dividida em **Categorias Padrão** (globais e inalteráveis) e **Categorias Personalizadas** (do **Usuário**).
- **Categoria Sugerida:** Nome de categoria proposto pela IA quando nenhuma existente se encaixa.
- **Tags:** Palavras-chave curtas associadas ao **Documento**.
- **Status de Análise:** `ANALISADO`, `PENDENTE_IA` ou `REVISADO`.
- **OCR:** *Optical Character Recognition* (Tesseract OCR).
- **JWT:** *JSON Web Token*.

---

## 2. Descrição Geral

### 2.1 Perspectiva do Produto
Sistema web *stateless* baseado em API REST protegida por JWT, preparado para execução completa via Docker Compose em máquinas locais sem GPU dedicada.

### 2.2 Funções do Sistema
- Registro e login de **Usuários** com emissão de token JWT.
- Listagem de **Categorias Padrão** e CRUD completo de **Categorias Personalizadas**.
- Recebimento unificado de **Documentos** (`arquivo` e/ou `texto`) com extração automática de texto e OCR.
- Análise automática com IA local, fallback para `PENDENTE_IA`, reanálise sob demanda e aceitação de **Categoria Sugerida**.
- Consulta paginada com filtros, edição manual (`REVISADO`) e exclusão de **Documentos**.
- Painel web estático integrado e documentação interativa via Swagger UI.

### 2.3 Usuários e Stakeholders
- **Usuário Autenticado:** Opera todas as funcionalidades de catálogo sobre seus próprios dados.
- **Avaliador / Desenvolvedor:** Testa e valida endpoints via Swagger UI, suíte de testes automatizados e painel web.

### 2.4 Restrições e Premissas
- Limite máximo de upload por arquivo: **25 MB**.
- OCR de PDFs escaneados limitado às **5 primeiras páginas** (150–200 DPI) para preservar tempo de resposta em CPU.
- Modelos de IA local recomendados para CPU/8 GB RAM: `qwen2.5:1.5b` ou `llama3.2:1b` com `num_ctx: 2048` e truncamento do texto enviado ao prompt.
- Nenhum binário de arquivo é persistido no banco no MVP (ADR-0001).

---

## 3. Requisitos Funcionais

### Módulo Autenticação
- **RF01 — Cadastro de Usuário (`POST /auth/register`):** Permitir registro público com nome, e-mail único e senha armazenada com hash BCrypt.
- **RF02 — Login JWT (`POST /auth/login`):** Autenticar credenciais e retornar token JWT válido para uso no cabeçalho `Authorization: Bearer <token>`.

### Módulo Categorias
- **RF03 — Listagem de Categorias (`GET /api/categorias`):** Retornar as 6 **Categorias Padrão** globais (`Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`) somadas às **Categorias Personalizadas** do **Usuário** autenticado.
- **RF04 — CRUD de Categorias Personalizadas (`POST`, `PUT /{id}`, `DELETE /{id}` em `/api/categorias`):** Permitir criação, renomeação e exclusão apenas de **Categorias Personalizadas** do próprio **Usuário**, bloqueando edição/exclusão de **Categorias Padrão** e bloqueando (`409 Conflict`) exclusão de categoria com **Documentos** vinculados.

### Módulo Documentos e Extração Híbrida
- **RF05 — Envio Unificado de Documento (`POST /api/documentos`):** Aceitar `multipart/form-data` com `arquivo` (opcional: `.txt`, `.pdf`, `.png`, `.jpg`), `texto` (opcional), `titulo` (opcional) e `categoriaId` (opcional). Se ambos `arquivo` e `texto` estiverem vazios, retornar `400 Bad Request`. Se vier `arquivo` + `texto`, extrair texto do arquivo e usar `texto` como orientação adicional para a IA.
- **RF06 — Extração Híbrida de Texto:** Extrair texto UTF-8 de `.txt`, texto selecionável de `.pdf` via Apache PDFBox e acionar Tesseract OCR (`por` + `eng`) para `.png`/`.jpg` ou `.pdf` com texto insuficiente (até 5 páginas).
- **RF07 — Listagem e Filtros (`GET /api/documentos`):** Listar **Documentos** do **Usuário** autenticado com paginação e filtros por `categoriaId`, `statusAnalise` e busca textual (`q`).
- **RF08 — Consulta, Edição Manual e Exclusão (`GET`, `PUT`, `DELETE` em `/api/documentos/{id}`):** Permitir visualizar detalhes, editar título/resumo/categoria/tags (atualizando `statusAnalise` para `REVISADO`) e excluir **Documentos** do próprio **Usuário**.

### Módulo Inteligência Artificial Local
- **RF09 — Análise Automática e Fallback (`AnalisadorDocumentoIA`):** Consultar o Ollama local com JSON Schema plano para gerar `resumo`, `tags` e selecionar `Categoria` existente (ou preencher `categoriaSugerida` + `Outros` apenas se nenhuma existente se adequar). Em falha/timeout, salvar com `statusAnalise = PENDENTE_IA`, categoria `Outros` e resumo provisório.
- **RF10 — Reanálise sob Demanda (`POST /api/documentos/{id}/analisar`):** Reenviar o texto extraído para a IA local, atualizando metadados para `ANALISADO` (ou `PENDENTE_IA` no fallback).
- **RF11 — Aceitar Categoria Sugerida (`POST /api/documentos/{id}/aceitar-sugestao`):** Validar `categoriaSugerida` preenchida (`400` se ausente), criar ou reutilizar a **Categoria Personalizada** do **Usuário**, vincular ao **Documento**, limpar `categoriaSugerida` e definir `statusAnalise = REVISADO`.

### Módulo Interface e Documentação
- **RF12 — Painel Web Demo (`/`):** Disponibilizar páginas estáticas para login/cadastro, envio unificado, filtros, edição, botão "Aceitar sugestão" e botão "Reanalisar".
- **RF13 — Documentação OpenAPI (`/swagger-ui.html`):** Expor todos os contratos, schemas e autenticação Bearer JWT no Swagger UI.

---

## 4. Requisitos Não Funcionais

- **RNF01 — Segurança:** Senhas com BCrypt; rotas protegidas exigindo Bearer JWT válido; isolamento estrito por `usuario_id`.
- **RNF02 — Desempenho em CPU:** Inferência configurada com `num_ctx: 2048`, `stream: false`, truncamento de texto (~3.000–4.000 caracteres) e timeout curto no `RestClient` para acionar fallback rapidamente sem travar a API.
- **RNF03 — Portabilidade e Infraestrutura:** PostgreSQL 16, Ollama e API executando em containers Docker via `docker-compose.yml`, com migrations versionadas pelo Flyway.
- **RNF04 — Tratamento de Falhas:** Respostas de erro padronizadas globalmente via `@RestControllerAdvice` (`400`, `401`, `403`, `404`, `409`, `413`, `500`).
- **RNF05 — Testabilidade:** Mínimo de 5 casos de testes automatizados (unitários e `MockMvc`), utilizando stub na fronteira `AnalisadorDocumentoIA` para determinismo.
- **RNF06 — Manutenibilidade:** Arquitetura modular respeitando separação Controller / Service / Repository / Portas de integração e vocabulário do `GLOSSARY.md`.

---

## 5. Regras de Negócio

As regras operacionais seguem integralmente a seção 5 do [BRD](docs/brd.md) (`RN01` a `RN08`).

---

## 6. Modelos e Diagramas

Os diagramas de Casos de Uso, Entidade-Relacionamento (DER), Classes de Domínio e Sequência estão documentados em [docs/diagramas.md](docs/diagramas.md).

---

## 7. Critérios de Aceitação

- **CA01:** Todos os endpoints protegidos rejeitam requisições sem JWT válido (`401`/`403`).
- **CA02:** Usuário A não consegue ler, editar, reanalisar ou excluir **Documentos** ou **Categorias Personalizadas** do Usuário B.
- **CA03:** Tentativa de editar/excluir **Categoria Padrão** global é rejeitada; tentativa de excluir **Categoria Personalizada** em uso retorna `409 Conflict`.
- **CA04:** Envio de arquivo `.txt`, `.pdf` selecionável e imagem/`.pdf` escaneado extrai texto corretamente; arquivos > 25 MB retornam `413`.
- **CA05:** Com Ollama offline, o cadastro retorna sucesso persistindo `statusAnalise = PENDENTE_IA`; ao religar e chamar `/analisar`, transita para `ANALISADO`.
- **CA06:** Edição manual altera `statusAnalise` para `REVISADO`; `aceitar-sugestao` cria/reutiliza a categoria e limpa `categoriaSugerida`.
- **CA07:** Suíte de testes automatizados executa e passa integralmente via Maven (`./mvnw test`).
