# ERS — Especificação de Requisitos de Software

## Archive — Catalogador Inteligente de Documentos com IA Local

| Item | Descrição |
| :--- | :--- |
| **Projeto** | Archive — Catalogador Inteligente de Documentos com IA Local |
| **Documento** | ERS (Especificação de Requisitos de Software) / SRS (*Software Requirements Specification*) |
| **Disciplina** | Desenvolvimento de Sistemas — Projeto Final |
| **Equipe** | Ramon Dantas Policarpo e João (dupla) |
| **Professor** | Daniel Lim-Apo |
| **Versão** | 2.0 |
| **Data** | 09/12/2026 |
| **Referências** | `doc-ers-orientacoes.md`, [BRD](./brd.md), [Diagramas](./diagramas.md), `GLOSSARY.md`, Spec #1, ADRs `0001`–`0004` |

### Histórico de revisões

| Versão | Data | Descrição |
| :--- | :--- | :--- |
| 1.0 | 08/12/2026 | Versão inicial a partir da Spec #1. |
| 2.0 | 09/12/2026 | Revisão completa alinhada ao código implementado: entradas, saídas e erros de cada requisito, regras de negócio detalhadas, modelos e critérios de aceitação rastreáveis aos testes automatizados. |

## Sumário

1. [Introdução](#1-introdução)
2. [Descrição Geral](#2-descrição-geral)
3. [Requisitos Funcionais](#3-requisitos-funcionais)
4. [Requisitos Não Funcionais](#4-requisitos-não-funcionais)
5. [Regras de Negócio](#5-regras-de-negócio)
6. [Modelos e Diagramas](#6-modelos-e-diagramas)
7. [Critérios de Aceitação](#7-critérios-de-aceitação)
8. [Matriz de Rastreabilidade](#8-matriz-de-rastreabilidade)

---

## 1. Introdução

### 1.1 Objetivo do Documento

Este documento especifica os requisitos funcionais e não funcionais, as regras de negócio, os modelos e os critérios de aceitação do sistema **Archive**. Ele detalha tecnicamente os requisitos de negócio do [BRD](./brd.md) e serve de contrato para o desenvolvimento, para os testes automatizados e para a validação final da solução pela equipe e pelo professor avaliador.

### 1.2 Escopo do Sistema

O **Archive** é uma API REST com painel web de demonstração que permite a cada **Usuário** autenticado catalogar **Documentos** enviados como texto colado e/ou arquivo (`.txt`, `.pdf`, `.png`, `.jpg`). O sistema:

- extrai o conteúdo textual dos arquivos (Apache PDFBox e, quando necessário, Tesseract OCR);
- consulta uma IA local (Ollama) para gerar **Resumo**, **Tags** e escolher a **Categoria** — ou preencher a **Categoria Sugerida**;
- salva o **Documento** em contingência (`PENDENTE_IA`) quando a IA está indisponível;
- oferece CRUD de **Categorias Personalizadas**, consulta com filtros, edição manual, reanálise e aceite da **Categoria Sugerida**.

Ficam fora do escopo: armazenamento do arquivo original (ADR-0001), IA em nuvem, compartilhamento entre **Usuários**, papéis de acesso avançados, processamento assíncrono e formatos diferentes de texto, `.txt`, `.pdf`, `.png` e `.jpg`.

### 1.3 Definições e Siglas

**Termos de domínio** (conforme [`GLOSSARY.md`](../GLOSSARY.md)):

| Termo | Definição |
| :--- | :--- |
| **Usuário** | Pessoa autenticada no sistema que envia, consulta, edita e organiza exclusivamente os seus próprios **Documentos** e **Categorias**. |
| **Documento** | Unidade de conteúdo catalogada pelo **Usuário**, composta pelo texto extraído de um envio (texto colado, arquivo ou imagem) e pelos metadados gerados ou editados (**Resumo**, **Categoria**, **Categoria Sugerida**, **Tags** e **Status de Análise**). |
| **Categoria** | Classificação principal para agrupar **Documentos**, dividida em **Categorias Padrão** (globais e inalteráveis) e **Categorias Personalizadas** (criadas, editadas e excluídas exclusivamente pelo **Usuário** dono). |
| **Categoria Padrão** | Uma das 6 **Categorias** globais do sistema: `Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`. |
| **Categoria Personalizada** | **Categoria** criada por um **Usuário** e visível apenas para ele. |
| **Categoria Sugerida** | Nome de **Categoria** proposto automaticamente pela análise de IA quando o conteúdo não se encaixa nas opções existentes, sem criar uma nova **Categoria** automaticamente. |
| **Tags** | Palavras-chave curtas associadas a um **Documento** para facilitar buscas e filtros transversais. |
| **Resumo** | Texto curto que sintetiza o conteúdo de um **Documento**, gerado pela IA ou editado pelo **Usuário**. |
| **Status de Análise** | `ANALISADO` (metadados gerados pela IA), `PENDENTE_IA` (salvo em contingência por indisponibilidade da IA) ou `REVISADO` (editado manualmente pelo **Usuário**). |
| **Resumo provisório** | Primeiros 200 caracteres do texto extraído, usados como **Resumo** quando a IA não responde. |
| **Orientação** | Texto enviado junto com um arquivo, repassado à IA como contexto adicional. |

**Siglas:**

| Sigla | Significado |
| :--- | :--- |
| API | *Application Programming Interface* |
| BRD | *Business Requirements Document* (Documento de Requisitos de Negócio) |
| CRUD | *Create, Read, Update, Delete* |
| DER | Diagrama Entidade-Relacionamento |
| DPI | *Dots per inch* (resolução de renderização das páginas para OCR) |
| ERS / SRS | Especificação de Requisitos de Software / *Software Requirements Specification* |
| IA | Inteligência Artificial |
| JPA | *Jakarta Persistence API* (ORM via Hibernate) |
| JWT | *JSON Web Token* |
| OCR | *Optical Character Recognition* (Tesseract OCR) |
| ORM | *Object-Relational Mapping* |
| RF / RNF / RN / CA | Requisito Funcional / Requisito Não Funcional / Regra de Negócio / Critério de Aceitação |
| REST | *Representational State Transfer* |

---

## 2. Descrição Geral

### 2.1 Perspectiva do Produto

O **Archive** é um sistema novo e autocontido, executado em três containers orquestrados por `docker-compose.yml`:

| Container | Tecnologia | Função |
| :--- | :--- | :--- |
| `archive-api` | Java 21, Spring Boot, Spring Security, Spring Data JPA, Flyway, Springdoc OpenAPI, Apache PDFBox, Tesseract OCR (`por` + `eng`) | API REST *stateless*, painel web estático, extração de texto e regras de negócio |
| `archive-postgres` | PostgreSQL 16 | Persistência de **Usuários**, **Categorias** e **Documentos** |
| `archive-ollama` | Ollama (modelo configurável, padrão `qwen2.5:1.5b`) | IA local para **Resumo**, **Tags** e classificação |

Arquitetura em camadas: `controller` → `service` → `repository` → `model`, com as integrações externas isoladas atrás das interfaces `ExtratorTextoDocumento`, `OcrExecutor` e `AnalisadorDocumentoIA`, o que permite substituí-las por *stubs* nos testes e por outros provedores no futuro. O diagrama de contexto está na seção 6.1.

### 2.2 Funções do Sistema

| Módulo | Funções |
| :--- | :--- |
| Autenticação | Cadastro de **Usuário**, login com emissão de JWT, proteção das rotas. |
| Categorias | Listagem de **Categorias Padrão** e **Personalizadas**; criação, renomeação e exclusão de **Categorias Personalizadas**. |
| Documentos | Envio unificado (texto e/ou arquivo), extração híbrida de texto, listagem paginada com filtros e busca, consulta, edição manual e exclusão. |
| IA local | Análise automática no envio, contingência `PENDENTE_IA`, reanálise sob demanda e aceite da **Categoria Sugerida**. |
| Interface e documentação | Painel web estático, Swagger UI e respostas de erro padronizadas. |

### 2.3 Usuários e Stakeholders

| Ator | Descrição | Interação com o sistema |
| :--- | :--- | :--- |
| **Visitante** | Pessoa ainda não autenticada | Apenas cadastro, login, painel web (páginas estáticas) e Swagger UI. |
| **Usuário** | Pessoa autenticada com JWT válido | Todas as funções de **Categorias** e **Documentos**, restritas aos próprios dados. |
| **Avaliador / desenvolvedor** | Professor e integradores | Testa a API via Swagger UI, coleção Postman (`docs/postman/archive-collection.json`), painel web e suíte de testes. |
| **Equipe de desenvolvimento** | Ramon Dantas Policarpo e João | Implementa, testa, documenta e mantém o sistema. |

Os interesses de cada stakeholder estão detalhados na seção 3 do [BRD](./brd.md).

### 2.4 Restrições e Premissas

**Restrições:**

| ID | Restrição |
| :--- | :--- |
| R01 | Back-end em Java 21 + Spring Boot com API REST; banco relacional PostgreSQL 16 com ORM (JPA/Hibernate) e migrations Flyway. |
| R02 | Toda a solução executa em containers Docker (`docker compose up`). |
| R03 | Upload limitado a **25 MB** por arquivo e por requisição (`spring.servlet.multipart.max-file-size` e `max-request-size`). |
| R04 | Formatos aceitos: texto colado, `.txt`, `.pdf`, `.png`, `.jpg`/`.jpeg`. |
| R05 | OCR de PDF limitado às **5 primeiras páginas**, renderizadas a **150 DPI**; tempo limite de 30 s por execução do Tesseract. |
| R06 | Chamada ao Ollama com `stream: false`, `num_ctx: 2048`, texto truncado em **3.500 caracteres**, JSON Schema plano, *connect timeout* de 5 s e *read timeout* configurável (`OLLAMA_TIMEOUT_SECONDS`, padrão 30 s). |
| R07 | O arquivo binário original não é persistido (ADR-0001). |
| R08 | Nenhuma integração com IA em nuvem nesta entrega. |

**Premissas:**

| ID | Premissa |
| :--- | :--- |
| P01 | A máquina de execução possui ao menos 8 GB de RAM e não precisa de GPU (modelos `qwen2.5:1.5b` ou `llama3.2:1b`). |
| P02 | O modelo configurado em `OLLAMA_MODEL` foi baixado previamente no container Ollama (`ollama pull`). Sem o modelo, o sistema opera em contingência (`PENDENTE_IA`). |
| P03 | A imagem da API contém `tesseract-ocr` e `tesseract-ocr-por` (instalados no `Dockerfile`). |
| P04 | O segredo JWT (`JWT_SECRET`) é configurado por variável de ambiente em ambientes reais. |
| P05 | A aplicação consumidora (painel web, Swagger UI ou Postman) envia o token no cabeçalho `Authorization: Bearer <token>`. |

---

## 3. Requisitos Funcionais

Prioridade: **Essencial** (sem ele o sistema não atende ao objetivo) ou **Importante** (agrega valor, mas o sistema funciona sem ele).

### 3.1 Módulo Autenticação

**RF01 — Cadastrar Usuário** · Essencial · `POST /auth/register` (público)

- **Entrada (JSON):** `name`, `email`, `password` — todos obrigatórios.
- **Processamento:** recusa e-mail já cadastrado; armazena a senha com hash BCrypt.
- **Saída:** `201 Created` com `{ name, email }`.
- **Erros:** `400` (campo vazio), `409` ("E-mail já cadastrado").

**RF02 — Fazer login** · Essencial · `POST /auth/login` (público)

- **Entrada (JSON):** `email`, `password`.
- **Processamento:** autentica as credenciais e emite JWT assinado (HMAC256) com `userId` e `email`, válido por 1 hora (`JWT_EXPIRATION_SECONDS`, padrão 3600).
- **Saída:** `200 OK` com `{ token }`.
- **Erros:** `400` (campo vazio), `401` (credenciais inválidas).

### 3.2 Módulo Categorias

Todas as rotas exigem JWT; sem token válido, a resposta é `401`.

**RF03 — Listar Categorias** · Essencial · `GET /api/categorias`

- **Saída:** `200 OK` com lista de `{ id, nome, padrao }` contendo as 6 **Categorias Padrão** seguidas das **Categorias Personalizadas** do **Usuário**, ordenadas por nome.

**RF04 — Criar Categoria Personalizada** · Essencial · `POST /api/categorias`

- **Entrada (JSON):** `nome` (obrigatório, até 100 caracteres; espaços nas pontas são removidos).
- **Saída:** `201 Created` com a **Categoria** criada (`padrao = false`).
- **Erros:** `400` (nome vazio ou longo demais), `409` (nome igual ao de uma **Categoria Padrão** ou de outra **Categoria Personalizada** do **Usuário**).

**RF05 — Renomear Categoria Personalizada** · Essencial · `PUT /api/categorias/{id}`

- **Entrada (JSON):** `nome`.
- **Saída:** `200 OK` com a **Categoria** atualizada.
- **Erros:** `400` (validação), `403` (**Categoria Padrão**), `404` (inexistente ou de outro **Usuário**), `409` (nome duplicado).

**RF06 — Excluir Categoria Personalizada** · Essencial · `DELETE /api/categorias/{id}`

- **Saída:** `204 No Content`.
- **Erros:** `403` (**Categoria Padrão**), `404` (inexistente ou de outro **Usuário**), `409` (possui **Documentos** vinculados).

### 3.3 Módulo Documentos e Extração Híbrida

Todas as rotas exigem JWT; sem token válido, a resposta é `401`. **Documentos** de outro **Usuário** sempre resultam em `404`.

**RF07 — Enviar Documento** · Essencial · `POST /api/documentos` (`multipart/form-data`)

- **Entrada:** `arquivo` (opcional), `texto` (opcional), `titulo` (opcional), `categoriaId` (opcional).
- **Processamento:**
  - sem `arquivo` e sem `texto` → `400` ("Informe um texto ou envie um arquivo");
  - apenas `texto` → o texto é o conteúdo; `tipoEntrada = TEXTO`;
  - apenas `arquivo` → conteúdo extraído (RF08); `tipoEntrada = ARQUIVO`;
  - `arquivo` + `texto` → conteúdo extraído do arquivo e `texto` usado como orientação para a IA; `tipoEntrada = ARQUIVO_COM_ORIENTACAO`;
  - **Categoria** inicial: a informada em `categoriaId` (deve ser **Padrão** ou do próprio **Usuário**) ou `Outros`;
  - título: o informado (até 200 caracteres), o nome do arquivo ou a primeira linha do texto (até 80 caracteres), nessa ordem;
  - executa a análise por IA (RF09) ou a contingência (RF10) e persiste o **Documento**.
- **Saída:** `201 Created` com `DocumentoResponse` (`id`, `titulo`, `nomeArquivoOriginal`, `tipoEntrada`, `conteudoExtraido`, `resumo`, `categoriaId`, `categoriaNome`, `categoriaSugerida`, `tags[]`, `statusAnalise`, `criadoEm`, `atualizadoEm`).
- **Erros:** `400` (sem conteúdo, formato não suportado, arquivo sem texto extraível), `404` (`categoriaId` inexistente ou de outro **Usuário**), `413` (arquivo acima de 25 MB).

**RF08 — Extrair texto do arquivo (extração híbrida)** · Essencial · `ExtratorTextoHibrido`

- `.txt` → leitura em UTF-8.
- `.pdf` → texto selecionável via Apache PDFBox (`PDFTextStripper`); se tiver menos de 30 caracteres, renderiza as até 5 primeiras páginas a 150 DPI e aplica OCR em cada uma.
- `.png`, `.jpg`, `.jpeg` → OCR direto com Tesseract (`-l por+eng`).
- O formato é identificado pela extensão do nome do arquivo ou, na ausência dela, pelo `Content-Type`.
- Formato não suportado ou texto final vazio → `400`.

**RF11 — Listar e filtrar Documentos** · Essencial · `GET /api/documentos`

- **Parâmetros (todos opcionais):** `categoriaId`, `statusAnalise` (`ANALISADO`, `PENDENTE_IA`, `REVISADO`), `q` (busca textual), `page` (padrão 0), `size` (padrão 10, limitado entre 1 e 100).
- **Processamento:** retorna apenas **Documentos** do **Usuário**, ordenados do mais recente para o mais antigo (`criadoEm` decrescente). A busca `q` não diferencia maiúsculas e procura em título, conteúdo extraído, **Resumo** e **Tags**.
- **Saída:** `200 OK` com página (`content`, `totalElements`, `totalPages`, ...) de `DocumentoResponse`.

**RF12 — Consultar Documento** · Essencial · `GET /api/documentos/{id}`

- **Saída:** `200 OK` com `DocumentoResponse` completo, incluindo o texto extraído.
- **Erros:** `404` (inexistente ou de outro **Usuário**).

**RF13 — Editar Documento manualmente** · Essencial · `PUT /api/documentos/{id}`

- **Entrada (JSON):** `titulo` (obrigatório, até 200 caracteres), `resumo` (opcional), `categoriaId` (obrigatório), `tags` (lista opcional).
- **Processamento:** atualiza os metadados; **Tags** são normalizadas (sem vazios e sem repetição); `statusAnalise = REVISADO`.
- **Saída:** `200 OK` com `DocumentoResponse`.
- **Erros:** `400` (validação), `404` (**Documento** ou **Categoria** inexistente ou de outro **Usuário**).

**RF14 — Excluir Documento** · Essencial · `DELETE /api/documentos/{id}`

- **Saída:** `204 No Content`.
- **Erros:** `404` (inexistente ou de outro **Usuário**).

### 3.4 Módulo Inteligência Artificial Local

**RF09 — Analisar Documento com IA** · Essencial · `AnalisadorDocumentoIA` / `OllamaAnalisadorDocumentoIA`

- **Entrada:** conteúdo extraído (truncado em 3.500 caracteres), orientação opcional e nomes das **Categorias** disponíveis ao **Usuário**.
- **Processamento:** `POST {OLLAMA_BASE_URL}/api/generate` com `model`, `prompt`, `stream: false`, `options.num_ctx: 2048` e `format` = JSON Schema com `resumo`, `categoriaEscolhida`, `categoriaSugerida` e `tags`. O prompt pede resumo de 2 a 3 frases, 2 a 5 **Tags** e a escolha de uma **Categoria** existente, permitindo `categoriaSugerida` somente se nenhuma servir (com `Outros` em `categoriaEscolhida`).
- **Aplicação do resultado (`DocumentoService`):**
  - **Resumo** da IA (ou resumo provisório, se vier vazio) e **Tags** normalizadas;
  - se o **Usuário** não informou `categoriaId` no envio: vincula a **Categoria** cujo nome coincide com `categoriaEscolhida` (sem diferenciar maiúsculas) ou `Outros` quando não houver correspondência; mantém a **Categoria Sugerida** apenas se a **Categoria** final for `Outros` e o nome sugerido não existir entre as disponíveis;
  - se o **Usuário** informou `categoriaId`: mantém a **Categoria** escolhida e limpa a **Categoria Sugerida**;
  - `statusAnalise = ANALISADO`.
- Nenhuma **Categoria** é criada nesta etapa.

**RF10 — Contingência `PENDENTE_IA`** · Essencial · `DocumentoService.aplicarAnaliseIA`

- **Gatilho:** qualquer exceção na análise (Ollama offline, erro HTTP, *timeout*, resposta vazia ou JSON inválido).
- **Processamento:** **Categoria** `Outros` (preservando a **Categoria** informada pelo **Usuário**, se houver), resumo provisório (primeiros 200 caracteres do texto), **Categoria Sugerida** vazia e `statusAnalise = PENDENTE_IA`. A falha é registrada em log e a requisição **não** retorna erro.

**RF15 — Reanalisar Documento** · Essencial · `POST /api/documentos/{id}/analisar`

- **Processamento:** reenvia o conteúdo extraído à IA (sem orientação), permitindo que a IA redefina a **Categoria**; aplica RF09 em caso de sucesso (`ANALISADO`) ou RF10 em caso de falha (`PENDENTE_IA`). Pode ser usado em qualquer **Status de Análise**.
- **Saída:** `200 OK` com `DocumentoResponse`.
- **Erros:** `404` (inexistente ou de outro **Usuário**).

**RF16 — Aceitar Categoria Sugerida** · Importante · `POST /api/documentos/{id}/aceitar-sugestao`

- **Processamento:** exige `categoriaSugerida` preenchida; procura entre as **Categorias** disponíveis ao **Usuário** uma com o mesmo nome (sem diferenciar maiúsculas) e a reutiliza, ou cria uma **Categoria Personalizada** (nome limitado a 100 caracteres); vincula o **Documento**, limpa `categoriaSugerida` e define `statusAnalise = REVISADO`.
- **Saída:** `200 OK` com `DocumentoResponse`.
- **Erros:** `400` ("Este documento não possui categoria sugerida"), `404` (inexistente ou de outro **Usuário**).

### 3.5 Módulo Interface e Documentação

**RF17 — Painel web de demonstração** · Importante · `GET /` (público)

- Páginas estáticas (HTML, CSS e JavaScript puro em `src/main/resources/static`) servidas pela própria API para login/cadastro, envio de texto e/ou arquivo com orientação, listagem com filtros, edição manual, "Aceitar sugestão", "Reanalisar" e exclusão, consumindo as rotas acima com o JWT.

**RF18 — Documentação interativa da API** · Essencial · `/swagger-ui.html` e `/v3/api-docs` (públicos)

- Swagger UI (Springdoc OpenAPI) com título "Archive API", rotas agrupadas em "Categorias" e "Documentos", descrição de cada operação e autenticação Bearer JWT.

---

## 4. Requisitos Não Funcionais

| ID | Categoria | Requisito | Como é atendido |
| :--- | :--- | :--- | :--- |
| **RNF01** | Segurança | Senhas nunca armazenadas em texto puro. | `BCryptPasswordEncoder`. |
| **RNF02** | Segurança | Todas as rotas, exceto `POST /auth/login`, `POST /auth/register`, Swagger (`/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`) e arquivos estáticos do painel (`/`, `/index.html`, `/css/**`, `/js/**`, `/favicon.ico`), exigem JWT válido; sem token, `401`. | `SecurityConfig` + `SecurityFilter`; sessão *stateless*; JWT HMAC256 com expiração configurável. |
| **RNF03** | Segurança / Privacidade | Isolamento estrito por **Usuário** em todas as operações; recursos de terceiros respondem `404` (sem revelar sua existência). | Consultas por `usuarioId` extraído do JWT (`findByIdAndUsuarioId`, filtros por `usuario.id`). |
| **RNF04** | Privacidade | Nenhum conteúdo de **Documento** é enviado para serviços externos. | IA executada no container Ollama local (ADR-0002). |
| **RNF05** | Desempenho | A análise por IA deve caber em computadores sem GPU, com 8 GB de RAM. | Modelos pequenos, `num_ctx: 2048`, texto truncado em 3.500 caracteres, `stream: false`, JSON Schema plano. |
| **RNF06** | Desempenho | O OCR não pode travar a aplicação em PDFs extensos. | Máximo de 5 páginas a 150 DPI; *timeout* de 30 s por execução do Tesseract. |
| **RNF07** | Disponibilidade | A indisponibilidade da IA não pode impedir o cadastro de **Documentos**. | *Connect timeout* de 5 s, *read timeout* configurável (padrão 30 s) e contingência `PENDENTE_IA` (RF10). |
| **RNF08** | Confiabilidade / Tratamento de falhas | Erros retornados em formato JSON padronizado: `timestamp`, `status`, `error`, `message`, `path`, `details`. | `GlobalExceptionHandler` (`@RestControllerAdvice`) para `400`, `401`, `403`, `404`, `409`, `413` e `500`; mensagens em português. |
| **RNF09** | Integridade de dados | Estrutura do banco versionada e validada na inicialização. | Migrations Flyway `V1`–`V3`; `spring.jpa.hibernate.ddl-auto=validate`; chaves estrangeiras e `NOT NULL`. |
| **RNF10** | Portabilidade | Execução idêntica em qualquer máquina com Docker. | `docker-compose.yml` com `postgres`, `ollama` e `api`; `Dockerfile` *multi-stage* com Tesseract; configuração por variáveis de ambiente. |
| **RNF11** | Usabilidade | Painel web simples e mensagens de erro claras em português; documentação interativa. | RF17, RF18, RNF08. |
| **RNF12** | Testabilidade | No mínimo 5 casos de teste automatizados, sem depender do Ollama nem do binário do Tesseract. | 10 testes JUnit/`MockMvc`; *stubs* de `AnalisadorDocumentoIA` e `OcrExecutor`. |
| **RNF13** | Manutenibilidade | Código modular em camadas, com integrações atrás de interfaces e vocabulário do `GLOSSARY.md`. | Pacotes `controller`, `service`, `repository`, `model`, `dto`, `exception`, `config`; interfaces `ExtratorTextoDocumento`, `OcrExecutor`, `AnalisadorDocumentoIA`. |
| **RNF14** | Escalabilidade / Extensibilidade | Permitir trocar o modelo de IA e, no futuro, o provedor, sem alterar regras de negócio. | `OLLAMA_MODEL` configurável; nova implementação de `AnalisadorDocumentoIA`. API *stateless* permite múltiplas instâncias. |

---

## 5. Regras de Negócio

As regras abaixo são as mesmas do [BRD, seção 5](./brd.md#5-regras-de-negócio), aqui relacionadas aos requisitos funcionais que as implementam.

| ID | Regra | Requisitos |
| :--- | :--- | :--- |
| **RN01** | Isolamento por **Usuário**: só o dono vê, edita, reanalisa e exclui seus **Documentos** e **Categorias Personalizadas**; recursos de terceiros resultam em `404`. | RF04–RF07, RF11–RF16 |
| **RN02** | 6 **Categorias Padrão** globais (`Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`), inseridas pela migration V2, não podem ser renomeadas nem excluídas (`403`). | RF03, RF05, RF06 |
| **RN03** | Nome de **Categoria Personalizada** único (sem diferenciar maiúsculas) frente às **Categorias Padrão** e às demais **Categorias Personalizadas** do mesmo **Usuário** (`409`). | RF04, RF05 |
| **RN04** | **Categoria Personalizada** com **Documentos** vinculados não pode ser excluída (`409`). | RF06 |
| **RN05** | Todo **Documento** possui **Categoria**; sem escolha do **Usuário**, inicia em `Outros`; a escolha explícita do **Usuário** no envio não é substituída pela IA. | RF07, RF09, RF10 |
| **RN06** | Envio exige texto ou arquivo; com ambos, o texto é orientação para a IA. | RF07 |
| **RN07** | Formatos `.txt`, `.pdf`, `.png`, `.jpg` até 25 MB; OCR em imagens e PDFs sem texto selecionável, até 5 páginas; arquivo sem texto extraível é recusado. | RF07, RF08 |
| **RN08** | A IA escolhe uma **Categoria** existente e só preenche a **Categoria Sugerida** (com o **Documento** em `Outros`) quando nenhuma servir; nunca cria **Categoria**. | RF09 |
| **RN09** | O aceite da **Categoria Sugerida** reutiliza ou cria a **Categoria Personalizada**, vincula o **Documento**, limpa a sugestão e marca `REVISADO`; sem sugestão, `400`. | RF16 |
| **RN10** | Falha da IA → **Documento** salvo como `PENDENTE_IA`, em `Outros` (salvo escolha do **Usuário**), com resumo provisório de 200 caracteres e sem **Categoria Sugerida**. | RF10 |
| **RN11** | Reanálise sob demanda substitui os metadados e define `ANALISADO`, ou aplica a RN10. | RF15 |
| **RN12** | Edição manual de metadados define `REVISADO`. | RF13 |
| **RN13** | O arquivo binário original não é armazenado; apenas nome original, texto extraído e metadados (ADR-0001). | RF07 |
| **RN14** | Título automático: nome do arquivo ou primeira linha do texto (até 80 caracteres). | RF07 |

---

## 6. Modelos e Diagramas

Os diagramas completos (Casos de Uso, Classes, Entidade-Relacionamento, Sequência e Estados) estão em [docs/diagramas.md](./diagramas.md). Esta seção traz o diagrama de contexto e um resumo dos casos de uso.

### 6.1 Diagrama de Contexto

```mermaid
flowchart LR
    V(("Visitante"))
    U(("Usuário"))
    AV(("Avaliador /<br/>desenvolvedor"))

    subgraph Docker["docker compose"]
        API["archive-api<br/>Spring Boot + painel web<br/>PDFBox + Tesseract OCR"]
        DB[("archive-postgres<br/>PostgreSQL 16")]
        OL["archive-ollama<br/>IA local"]
    end

    V -->|"cadastro e login"| API
    U -->|"HTTP + JWT<br/>(painel web ou API)"| API
    AV -->|"Swagger UI / Postman"| API
    API -->|"JPA / Flyway"| DB
    API -->|"POST /api/generate"| OL
```

### 6.2 Casos de Uso por módulo

| Módulo | Casos de uso | Requisitos |
| :--- | :--- | :--- |
| Autenticação | UC01 Cadastrar Usuário, UC02 Fazer login | RF01, RF02 |
| Categorias | UC03 Listar, UC04 Criar, UC05 Renomear, UC06 Excluir | RF03–RF06 |
| Documentos | UC07 Enviar, UC08 Extrair texto, UC11 Listar e filtrar, UC12 Consultar, UC13 Editar, UC16 Excluir | RF07, RF08, RF11–RF14 |
| IA local | UC09 Analisar, UC10 Contingência `PENDENTE_IA`, UC14 Reanalisar, UC15 Aceitar Categoria Sugerida | RF09, RF10, RF15, RF16 |

### 6.3 Modelo de dados (resumo)

| Tabela | Principais colunas | Relacionamentos |
| :--- | :--- | :--- |
| `users` | `id`, `name`, `email` (único), `password` (hash) | 1:N com `categorias` e `documentos` |
| `categorias` | `id`, `nome`, `padrao`, `usuario_id` (nulo nas **Categorias Padrão**) | N:1 com `users`; 1:N com `documentos` |
| `documentos` | `id`, `usuario_id`, `categoria_id`, `titulo`, `nome_arquivo_original`, `tipo_entrada`, `conteudo_extraido`, `resumo`, `categoria_sugerida`, `tags`, `status_analise`, `criado_em`, `atualizado_em` | N:1 com `users` e `categorias` |

---

## 7. Critérios de Aceitação

Formato: **Dado** (contexto) / **Quando** (ação) / **Então** (resultado esperado). A coluna "Verificação" indica o teste automatizado que comprova o critério ou, quando não há teste automatizado, a verificação manual.

| ID | Critério | Requisitos | Verificação |
| :--- | :--- | :--- | :--- |
| **CA01** | **Dado** um e-mail novo, **quando** o visitante se cadastra e faz login, **então** recebe `201` e depois `200` com JWT, e consegue acessar uma rota protegida com esse token. | RF01, RF02 | `AuthControllerTest.deveRegistrarFazerLoginEAcessarRotaProtegidaComJwt` |
| **CA02** | **Dado** um e-mail já cadastrado ou credenciais erradas, **quando** o visitante tenta cadastro ou login, **então** recebe `409` ou `401` com corpo de erro padronizado. | RF01, RF02, RNF08 | `AuthControllerTest` (ambos os testes) |
| **CA03** | **Dado** uma requisição sem JWT, **quando** acessa `/api/categorias` ou `/api/documentos`, **então** recebe `401`; o Swagger (`/v3/api-docs`) permanece público. | RNF02, RF18 | `AuthControllerTest.deveRetornar401PadronizadoParaCredenciaisInvalidasELiberarOpenApi`, `CategoriaControllerTest` |
| **CA04** | **Dado** um **Usuário** autenticado, **quando** lista **Categorias**, **então** recebe as 6 **Categorias Padrão** mais apenas as suas **Categorias Personalizadas**. | RF03 | `CategoriaControllerTest.deveListarCategoriasPadraoEGerenciarPersonalizadasComIsolamento` |
| **CA05** | **Dado** uma **Categoria Padrão**, **quando** o **Usuário** tenta renomeá-la ou excluí-la, **então** recebe `403`. | RF05, RF06, RN02 | `CategoriaControllerTest` |
| **CA06** | **Dado** um nome já usado por uma **Categoria Padrão** ou por outra **Categoria Personalizada** do **Usuário**, **quando** cria ou renomeia, **então** recebe `409`. | RF04, RF05, RN03 | `CategoriaControllerTest` |
| **CA07** | **Dado** a **Categoria Personalizada** do Usuário A, **quando** o Usuário B tenta renomeá-la ou excluí-la, **então** recebe `404`. | RF05, RF06, RN01 | `CategoriaControllerTest` |
| **CA08** | **Dado** uma **Categoria Personalizada** com **Documento** vinculado, **quando** o **Usuário** tenta excluí-la, **então** recebe `409`. | RF06, RN04 | `DocumentoControllerTest.deveExecutarCrudFiltrosIsolamentoEBloqueioDeCategoriaEmUso` |
| **CA09** | **Dado** um envio sem texto e sem arquivo, **quando** chama `POST /api/documentos`, **então** recebe `400`. | RF07, RN06 | `DocumentoControllerTest` |
| **CA10** | **Dado** arquivos `.txt` e `.pdf` com texto selecionável, **quando** são enviados, **então** o texto é extraído sem OCR; **dado** uma imagem ou PDF sem texto, **então** o OCR é acionado em no máximo 5 páginas; **dado** um formato não suportado, **então** a extração é recusada. | RF08, RN07 | `ExtratorTextoHibridoTest` (3 testes) |
| **CA11** | **Dado** um arquivo maior que 25 MB, **quando** é enviado, **então** a API responde `413` com a mensagem "Arquivo excede o limite máximo permitido de 25 MB". | RF07, RN07, RNF08 | Manual (Swagger UI ou Postman) |
| **CA12** | **Dado** a IA disponível, **quando** um **Documento** é enviado sem `categoriaId`, **então** recebe **Resumo**, **Tags**, **Categoria** escolhida pela IA e `statusAnalise = ANALISADO`; se nenhuma **Categoria** servir, fica em `Outros` com **Categoria Sugerida** preenchida e nenhuma **Categoria** é criada. | RF09, RN08 | `DocumentoIaIntegrationTest.deveClassificarComIaSugerirCategoriaEAceitarSugestao` |
| **CA13** | **Dado** um **Documento** com **Categoria Sugerida**, **quando** o **Usuário** aceita a sugestão, **então** a **Categoria Personalizada** é criada (ou reutilizada) e vinculada, a sugestão é limpa e o status vira `REVISADO`; **dado** um **Documento** sem sugestão, **então** recebe `400`. | RF16, RN09 | `DocumentoIaIntegrationTest.deveClassificarComIaSugerirCategoriaEAceitarSugestao` |
| **CA14** | **Dado** a IA indisponível, **quando** um **Documento** é enviado, **então** a resposta é `201` com `statusAnalise = PENDENTE_IA`, **Categoria** `Outros` e resumo provisório; **quando** a IA volta e o **Usuário** reanalisa, **então** o status vira `ANALISADO`. | RF10, RF15, RN10, RN11 | `DocumentoIaIntegrationTest.deveAplicarFallbackPendenteIaEReanalisarQuandoIaVoltar` |
| **CA15** | **Dado** **Documentos** de dois **Usuários**, **quando** um deles lista, consulta, edita ou exclui, **então** só enxerga os próprios e recebe `404` para os do outro. | RF11–RF14, RN01 | `DocumentoControllerTest` |
| **CA16** | **Dado** vários **Documentos**, **quando** o **Usuário** filtra por `categoriaId`, `statusAnalise` ou `q`, **então** recebe apenas os correspondentes, paginados. | RF11 | `DocumentoControllerTest` (filtros `q` e `categoriaId`); filtro `statusAnalise` verificado manualmente |
| **CA17** | **Dado** um **Documento**, **quando** o **Usuário** edita título, **Resumo**, **Categoria** ou **Tags**, **então** os dados são salvos e o status vira `REVISADO`. | RF13, RN12 | `DocumentoControllerTest` |
| **CA18** | **Dado** o ambiente Docker, **quando** se executa `docker compose up`, **então** API, banco e Ollama sobem, as migrations são aplicadas e o Swagger UI fica acessível em `/swagger-ui.html`. | RF18, RNF09, RNF10 | Manual |
| **CA19** | **Dado** o painel web, **quando** o **Usuário** faz login e executa envio, filtro, edição, reanálise, aceite de sugestão e exclusão, **então** todas as operações refletem as regras acima. | RF17 | Manual (demonstração) |
| **CA20** | **Dado** o código-fonte, **quando** se executa `./mvnw test`, **então** todos os testes automatizados (no mínimo 5) passam sem Ollama nem Tesseract instalados. | RNF12 | `./mvnw test` |

---

## 8. Matriz de Rastreabilidade

| Requisito de negócio (BRD) | Requisitos funcionais | Requisitos não funcionais | Critérios de aceitação |
| :--- | :--- | :--- | :--- |
| RB01 — Cadastro e autenticação | RF01, RF02 | RNF01, RNF02 | CA01, CA02, CA03 |
| RB02 — Isolamento por **Usuário** | RF04–RF07, RF11–RF16 | RNF03 | CA07, CA15 |
| RB03 — Envio unificado | RF07 | RNF11 | CA09, CA11 |
| RB04 — Extração de texto | RF08 | RNF06 | CA10 |
| RB05 — IA local | RF09 | RNF04, RNF05 | CA12 |
| RB06 — Contingência | RF10 | RNF07 | CA14 |
| RB07 — Gestão de **Categorias** | RF03–RF06 | RNF09 | CA04, CA05, CA06, CA08 |
| RB08 — **Categoria Sugerida** sem criação automática | RF09, RF16 | — | CA12, CA13 |
| RB09 — Curadoria manual | RF13, RF14, RF15 | — | CA14, CA17 |
| RB10 — Localização de **Documentos** | RF11, RF12 | — | CA16 |
| RB11 — Demonstração e documentação | RF17, RF18 | RNF08, RNF10, RNF12, RNF13 | CA18, CA19, CA20 |

---

> **Exportação para PDF:** os diagramas deste documento são blocos Mermaid. Para gerar o PDF, use a extensão *Markdown PDF* ou *Markdown Preview Enhanced* do VS Code, ou converta com `@mermaid-js/mermaid-cli` + `pandoc` (detalhes em [Diagramas, seção 6](./diagramas.md#6-exportação-para-pdf)).
