# BRD — Documento de Requisitos de Negócio

## Archive — Catalogador Inteligente de Documentos com IA Local

| Item | Descrição |
| :--- | :--- |
| **Projeto** | Archive — Catalogador Inteligente de Documentos com IA Local |
| **Documento** | BRD (*Business Requirements Document*) |
| **Disciplina** | Desenvolvimento de Sistemas — Projeto Final |
| **Equipe** | Ramon Dantas Policarpo e João (dupla) |
| **Professor** | Daniel Lim-Apo |
| **Versão** | 2.0 |
| **Data** | 09/12/2026 |
| **Referências** | `doc-brd-orientacoes.md`, `GLOSSARY.md`, Spec #1, ADRs `0001`–`0004`, [ERS](./ers.md) e [Diagramas](./diagramas.md) |

### Histórico de revisões

| Versão | Data | Descrição |
| :--- | :--- | :--- |
| 1.0 | 08/12/2026 | Versão inicial a partir da Spec #1. |
| 2.0 | 09/12/2026 | Revisão completa alinhada ao código implementado e ao `GLOSSARY.md`; inclusão de fluxos de processo e critérios de sucesso mensuráveis. |

## Sumário

1. [Introdução](#1-introdução)
2. [Objetivos de Negócio](#2-objetivos-de-negócio)
3. [Stakeholders](#3-stakeholders)
4. [Requisitos de Negócio](#4-requisitos-de-negócio)
5. [Regras de Negócio](#5-regras-de-negócio)
6. [Fluxos de Processo](#6-fluxos-de-processo)
7. [Critérios de Sucesso](#7-critérios-de-sucesso)
8. [Glossário](#8-glossário)

---

## 1. Introdução

### 1.1 Objetivo do Documento

Este Documento de Requisitos de Negócio (BRD) descreve, de forma clara e objetiva, o problema de negócio que o **Archive** resolve, os objetivos estratégicos da solução, os stakeholders envolvidos, os requisitos e as regras de negócio, os fluxos de processo e os critérios de sucesso. Ele é a base para o detalhamento técnico feito na Especificação de Requisitos de Software ([ERS](./ers.md)) e nos [Diagramas](./diagramas.md).

### 1.2 Escopo do Projeto

**Dentro do escopo:**

- Cadastro e login de **Usuários** com autenticação por token JWT.
- Catálogo individual de **Documentos** por **Usuário**, com isolamento estrito entre usuários.
- Envio unificado de **Documentos** por texto colado e/ou arquivo (`.txt`, `.pdf`, `.png`, `.jpg`) de até 25 MB.
- Extração automática do conteúdo textual, inclusive por OCR (reconhecimento óptico de caracteres) para imagens e PDFs escaneados.
- Análise por Inteligência Artificial executada localmente (Ollama) para gerar **Resumo**, **Tags** e classificar o **Documento** em uma **Categoria** existente, ou propor uma **Categoria Sugerida**.
- Contingência quando a IA local está indisponível (**Status de Análise** `PENDENTE_IA`) e reanálise sob demanda.
- Gestão de **Categorias**: 6 **Categorias Padrão** globais e **Categorias Personalizadas** de cada **Usuário**.
- Revisão manual dos metadados (**Status de Análise** `REVISADO`), busca e filtros.
- Painel web simples para demonstração e API REST documentada (Swagger UI).
- Execução completa em containers Docker (PostgreSQL, Ollama e API).

**Fora do escopo (MVP):**

- Armazenamento do arquivo binário original (em banco, disco ou *object storage*) — ADR-0001.
- Integração com provedores de IA em nuvem (Groq, Google Gemini); apenas a interface de extensão é mantida.
- Compartilhamento de **Documentos** ou **Categorias Personalizadas** entre **Usuários**, papéis de acesso avançados (RBAC) e processamento assíncrono com mensageria.
- Formatos além de texto, `.txt`, `.pdf`, `.png` e `.jpg` (ex.: `.docx`, `.xlsx`).

### 1.3 Problema ou Oportunidade de Negócio

Pessoas, estudantes e pequenas equipes acumulam comprovantes, contratos, materiais acadêmicos, anotações e imagens digitalizadas sem nenhuma padronização. Para encontrar uma informação depois, é preciso abrir item por item; para organizar, é preciso ler, resumir e classificar manualmente cada conteúdo, o que consome tempo e gera classificações inconsistentes.

As alternativas disponíveis têm dois problemas:

1. **Soluções em nuvem** dependem de APIs pagas e enviam conteúdo potencialmente sensível (contratos, dados financeiros, documentos pessoais) para servidores de terceiros.
2. **Cadastros manuais tradicionais** exigem preenchimento repetitivo de resumo, classificação e palavras-chave.

**Oportunidade:** modelos de linguagem pequenos (ex.: `qwen2.5:1.5b`, `llama3.2:1b`) já rodam em computadores comuns, sem GPU. O **Archive** aproveita essa oportunidade para automatizar resumo, classificação e indexação textual de forma 100% local, mantendo o **Usuário** no controle da organização final e garantindo que nenhum envio seja perdido quando a IA estiver indisponível.

---

## 2. Objetivos de Negócio

| ID | Objetivo | Benefício esperado | Indicador |
| :--- | :--- | :--- | :--- |
| **ON01** | Reduzir o tempo de catalogação | Aumento de produtividade: o **Usuário** só envia o conteúdo; texto, **Resumo**, **Tags** e **Categoria** são preenchidos automaticamente. | Campos de catalogação preenchidos pelo **Usuário** no envio: apenas o conteúdo (título e **Categoria** opcionais). |
| **ON02** | Garantir privacidade e custo zero de IA | Nenhum conteúdo enviado a serviços externos; sem custo por requisição de API. | 100% das análises executadas no container Ollama local. |
| **ON03** | Assegurar disponibilidade contínua do cadastro | Redução de erros e retrabalho: nenhum envio é perdido por falha da IA. | 100% dos envios válidos persistidos mesmo com a IA desligada. |
| **ON04** | Manter organização consistente sob controle do **Usuário** | Redução de classificações duplicadas ou desordenadas. | Nenhuma **Categoria** criada sem ação explícita do **Usuário**. |
| **ON05** | Facilitar a localização de informações | Melhoria na recuperação de conteúdo antigo, inclusive de imagens e PDFs escaneados. | Busca textual cobrindo título, texto extraído, **Resumo** e **Tags**. |
| **ON06** | Proteger a privacidade entre usuários | Confiança no uso do sistema por várias pessoas na mesma instalação. | Zero acessos a **Documentos** ou **Categorias Personalizadas** de outro **Usuário**. |

---

## 3. Stakeholders

| Stakeholder | Papel | Interesses | Responsabilidades |
| :--- | :--- | :--- | :--- |
| **Usuário** | Pessoa autenticada que utiliza o **Archive** | Catalogar rapidamente seus **Documentos**, encontrá-los depois e manter seus dados privados | Cadastrar-se, enviar conteúdos, revisar os metadados gerados, aceitar ou ignorar **Categorias Sugeridas** e manter suas **Categorias Personalizadas** |
| **Equipe de Desenvolvimento** (Ramon Dantas Policarpo e João) | Responsável pela solução | Entregar um sistema funcional, bem arquitetado e documentado dentro do prazo | Levantar requisitos, modelar o domínio, implementar API, IA local, OCR e painel web, testar e documentar (BRD, ERS, Diagramas e Evidências) |
| **Professor Avaliador** (Daniel Lim-Apo) | Patrocinador acadêmico e avaliador | Verificar a aderência aos requisitos da disciplina (autenticação, CRUD, Swagger, tratamento de erros, testes, Docker, arquitetura e documentação) | Avaliar entregáveis e a apresentação em sala |
| **Turma** | Público da apresentação | Compreender a solução e o uso de IA local | Assistir à demonstração |
| **Avaliador técnico / desenvolvedor integrador** | Consumidor da API | Testar e integrar a API com clareza | Utilizar o Swagger UI, a coleção Postman e as respostas de erro padronizadas |

---

## 4. Requisitos de Negócio

| ID | Requisito de negócio | Objetivos atendidos |
| :--- | :--- | :--- |
| **RB01** | O sistema deve permitir que cada pessoa crie seu cadastro de **Usuário** e acesse o sistema somente após autenticação. | ON06 |
| **RB02** | O sistema deve garantir que **Documentos** e **Categorias Personalizadas** sejam acessíveis exclusivamente pelo **Usuário** dono. | ON06 |
| **RB03** | O sistema deve permitir catalogar **Documentos** em um único fluxo, a partir de texto colado, de arquivo (`.txt`, `.pdf`, `.png`, `.jpg`) ou de arquivo acompanhado de texto de orientação. | ON01, ON05 |
| **RB04** | O sistema deve extrair automaticamente o conteúdo textual dos arquivos enviados, incluindo imagens e PDFs escaneados, e guardar esse texto para consulta. | ON01, ON05 |
| **RB05** | O sistema deve gerar automaticamente **Resumo**, **Tags** e a **Categoria** de cada **Documento** usando IA executada localmente. | ON01, ON02 |
| **RB06** | O sistema deve concluir o cadastro de qualquer **Documento** válido mesmo quando a IA local estiver indisponível, sinalizando-o para análise posterior. | ON03 |
| **RB07** | O sistema deve oferecer um conjunto mínimo e fixo de **Categorias Padrão** e permitir que cada **Usuário** crie, renomeie e exclua suas **Categorias Personalizadas**. | ON04 |
| **RB08** | A IA não pode criar **Categorias** por iniciativa própria; quando nenhuma existente servir, deve apenas propor uma **Categoria Sugerida**, que o **Usuário** pode aceitar com um único comando. | ON04 |
| **RB09** | O **Usuário** deve poder revisar manualmente os metadados de um **Documento**, solicitar nova análise por IA e excluir **Documentos**. | ON01, ON03, ON04 |
| **RB10** | O sistema deve permitir localizar **Documentos** por **Categoria**, por **Status de Análise** e por busca textual. | ON05 |
| **RB11** | A solução deve ser demonstrável por um painel web e por uma API documentada, executando inteiramente em containers Docker. | — (requisito acadêmico) |

---

## 5. Regras de Negócio

| ID | Regra de negócio | Impacto no processo |
| :--- | :--- | :--- |
| **RN01** | **Isolamento por Usuário:** um **Usuário** só pode visualizar, editar, reanalisar e excluir os próprios **Documentos** e as próprias **Categorias Personalizadas**. Recursos de outro **Usuário** são tratados como inexistentes. | Toda consulta é filtrada pelo **Usuário** autenticado. |
| **RN02** | **Categorias Padrão globais e inalteráveis:** existem 6 **Categorias Padrão** (`Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`) visíveis a todos os **Usuários**. Nenhum **Usuário** pode renomeá-las ou excluí-las. | Garante opções mínimas para a IA e um destino seguro (`Outros`) para contingência. |
| **RN03** | **Nome de Categoria único no escopo:** o nome de uma **Categoria Personalizada** não pode repetir o nome de uma **Categoria Padrão** nem de outra **Categoria Personalizada** do mesmo **Usuário** (sem diferenciar maiúsculas de minúsculas). **Usuários** diferentes podem ter **Categorias Personalizadas** com o mesmo nome. | Evita duplicidade na organização. |
| **RN04** | **Categoria em uso não pode ser excluída:** uma **Categoria Personalizada** com pelo menos um **Documento** vinculado não pode ser excluída. | Nenhum **Documento** fica sem **Categoria**. |
| **RN05** | **Todo Documento tem Categoria:** se o **Usuário** não escolher uma **Categoria** no envio, o **Documento** começa em `Outros` e a IA define a mais adequada. Se o **Usuário** escolher, a IA não substitui essa escolha no envio. | Respeita a decisão explícita do **Usuário**. |
| **RN06** | **Envio unificado:** o envio exige ao menos texto ou arquivo. Com apenas texto, ele é o conteúdo do **Documento**; com arquivo, o conteúdo é extraído do arquivo; com ambos, o texto atua como orientação adicional para a IA. | Um único fluxo atende anotações rápidas e arquivos. |
| **RN07** | **Formatos e limites:** são aceitos `.txt`, `.pdf`, `.png` e `.jpg` de até 25 MB. PDFs sem texto selecionável e imagens passam por OCR, limitado às 5 primeiras páginas do PDF. Arquivos dos quais não se consegue extrair texto são recusados. | Equilibra cobertura de formatos e tempo de resposta em computadores sem GPU. |
| **RN08** | **IA classifica sem criar Categoria:** a IA recebe as **Categorias** disponíveis ao **Usuário** (Padrão + Personalizadas) e deve escolher uma delas. Somente quando nenhuma se adequar, o **Documento** fica em `Outros` e a IA preenche a **Categoria Sugerida**, sem criar registro de **Categoria**. | O **Usuário** mantém o controle da organização. |
| **RN09** | **Aceite da Categoria Sugerida:** ao aceitar, o sistema reutiliza a **Categoria** de mesmo nome se já existir ou cria a **Categoria Personalizada**, vincula o **Documento** a ela, limpa a **Categoria Sugerida** e marca o **Status de Análise** como `REVISADO`. Sem **Categoria Sugerida**, o aceite é recusado. | Adoção de nova classificação com um único comando. |
| **RN10** | **Contingência `PENDENTE_IA`:** se a IA local estiver offline, retornar erro, resposta inválida ou exceder o tempo limite, o **Documento** é salvo mesmo assim com **Status de Análise** `PENDENTE_IA`, **Categoria** `Outros` (exceto se o **Usuário** tiver escolhido outra), sem **Categoria Sugerida** e com resumo provisório (primeiros 200 caracteres do texto). | Nenhum envio é perdido. |
| **RN11** | **Reanálise sob demanda:** o **Usuário** pode pedir nova análise por IA de qualquer **Documento** seu. Com a IA disponível, os metadados (**Resumo**, **Tags**, **Categoria** e **Categoria Sugerida**) são substituídos e o status passa a `ANALISADO`; caso contrário, aplica-se a RN10. | Recupera os **Documentos** em `PENDENTE_IA`. |
| **RN12** | **Revisão manual:** toda edição manual de título, **Resumo**, **Categoria** ou **Tags** marca o **Status de Análise** como `REVISADO`. | Registra que o conteúdo foi validado por uma pessoa. |
| **RN13** | **Sem arquivo original:** o sistema guarda apenas o texto extraído, o nome do arquivo original e os metadados; o arquivo binário não é armazenado (ADR-0001). | Reduz armazenamento e complexidade no MVP. |
| **RN14** | **Título automático:** se o **Usuário** não informar título, o **Documento** recebe o nome do arquivo original ou, para texto colado, a primeira linha do texto (até 80 caracteres). | Todo **Documento** é identificável na listagem. |

---

## 6. Fluxos de Processo

### 6.1 Processo atual (sem o Archive)

```mermaid
flowchart TD
    A["Pessoa recebe ou produz um conteúdo<br/>(comprovante, contrato, material, imagem)"] --> B["Salva em local qualquer<br/>(e-mail, celular, computador)"]
    B --> C{"Precisa organizar?"}
    C -- Não --> D["Conteúdo fica disperso"]
    C -- Sim --> E["Lê o conteúdo inteiro"]
    E --> F["Resume e classifica manualmente"]
    F --> G["Registra palavras-chave manualmente"]
    D --> H["Busca futura lenta:<br/>abre item por item"]
    G --> H
```

### 6.2 Processo futuro: catalogação de um Documento

```mermaid
flowchart TD
    A(["Usuário autenticado"]) --> B["Envia texto e/ou arquivo<br/>(título e Categoria opcionais)"]
    B --> C{"Informou texto<br/>ou arquivo?"}
    C -- Nenhum --> X1["Envio recusado (400)"]
    C -- Sim --> D{"Há arquivo?"}
    D -- Não --> E["Texto colado vira o conteúdo"]
    D -- Sim --> F{"Formato aceito<br/>e até 25 MB?"}
    F -- Não --> X2["Envio recusado (400 / 413)"]
    F -- Sim --> G["Extrai texto<br/>(.txt UTF-8 ou .pdf PDFBox)"]
    G --> H{"PDF sem texto<br/>ou imagem?"}
    H -- Sim --> I["OCR Tesseract<br/>(até 5 páginas)"]
    H -- Não --> J["Texto extraído"]
    I --> J
    J --> K{"Texto extraído<br/>está vazio?"}
    K -- Sim --> X3["Envio recusado (400)"]
    K -- Não --> L["Conteúdo do Documento<br/>(texto enviado vira orientação)"]
    E --> M["IA local analisa com as<br/>Categorias disponíveis"]
    L --> M
    M --> N{"IA respondeu<br/>no tempo limite?"}
    N -- Sim --> O["Resumo, Tags e Categoria<br/>(ou Outros + Categoria Sugerida)"]
    O --> P["Documento salvo como ANALISADO"]
    N -- Não --> Q["Categoria Outros e<br/>resumo provisório"]
    Q --> R["Documento salvo como PENDENTE_IA"]
```

### 6.3 Processo futuro: curadoria pelo Usuário

```mermaid
flowchart TD
    A(["Usuário consulta seus Documentos"]) --> B{"Situação do Documento"}
    B -- "PENDENTE_IA" --> C["Solicita reanálise"]
    C --> D{"IA disponível?"}
    D -- Sim --> E["Status ANALISADO"]
    D -- Não --> F["Permanece PENDENTE_IA"]
    B -- "Possui Categoria Sugerida" --> G{"Aceita a sugestão?"}
    G -- Sim --> H["Categoria Personalizada criada ou reutilizada<br/>Status REVISADO"]
    G -- Não --> I["Mantém em Outros<br/>ou edita manualmente"]
    B -- "Metadados incorretos" --> J["Edita título, Resumo,<br/>Categoria e Tags"]
    I --> J
    J --> K["Status REVISADO"]
    B -- "Obsoleto" --> L["Exclui o Documento"]
```

### 6.4 Processo futuro: gestão de Categorias

```mermaid
flowchart TD
    A(["Usuário"]) --> B{"Ação sobre Categoria"}
    B -- Criar --> C{"Nome já existe entre as<br/>Padrão ou nas suas?"}
    C -- Sim --> X1["Recusado (409)"]
    C -- Não --> D["Categoria Personalizada criada"]
    B -- "Renomear / Excluir" --> E{"É Categoria Padrão?"}
    E -- Sim --> X2["Recusado (403)"]
    E -- Não --> F{"Pertence ao Usuário?"}
    F -- Não --> X3["Não encontrada (404)"]
    F -- Sim --> G{"Excluir com<br/>Documentos vinculados?"}
    G -- Sim --> X4["Recusado (409)"]
    G -- Não --> H["Operação concluída"]
```

---

## 7. Critérios de Sucesso

| ID | Critério de sucesso | Forma de verificação | Objetivo / RB |
| :--- | :--- | :--- | :--- |
| **CS01** | 100% dos envios válidos (texto, `.txt`, `.pdf` selecionável ou escaneado, `.png`, `.jpg` até 25 MB) resultam em **Documento** catalogado com texto pesquisável. | Testes `ExtratorTextoHibridoTest` e `DocumentoControllerTest`; demonstração no painel. | ON01, ON05 / RB03, RB04 |
| **CS02** | Com o container Ollama desligado, o envio continua retornando sucesso (`201`) e o **Documento** fica em `PENDENTE_IA`; ao religar a IA e reanalisar, passa a `ANALISADO`. | Teste `DocumentoIaIntegrationTest` (cenário de contingência) e demonstração com a IA desligada. | ON03 / RB06, RB09 |
| **CS03** | Com a IA ativa, **Resumo**, **Tags** e **Categoria** são preenchidos automaticamente sem criação de **Categoria** pela IA; a **Categoria Sugerida** só vira **Categoria** após aceite do **Usuário**. | Teste `DocumentoIaIntegrationTest` (cenário de sugestão e aceite). | ON01, ON04 / RB05, RB08 |
| **CS04** | Nenhum **Usuário** consegue consultar, alterar, reanalisar ou excluir **Documentos** ou **Categorias Personalizadas** de outro **Usuário**. | Testes `CategoriaControllerTest` e `DocumentoControllerTest` com dois **Usuários**. | ON06 / RB01, RB02 |
| **CS05** | **Categorias Padrão** não podem ser alteradas ou excluídas, e **Categorias Personalizadas** em uso não podem ser excluídas. | Testes `CategoriaControllerTest` e `DocumentoControllerTest`. | ON04 / RB07 |
| **CS06** | Nenhum dado enviado ao **Archive** sai do ambiente local. | Revisão da configuração: a única IA chamada é o Ollama em `docker-compose.yml`. | ON02 / RB05 |
| **CS07** | A aplicação sobe com `docker compose up`, expõe o Swagger UI, possui ao menos 5 testes automatizados passando (`./mvnw test`) e o fluxo completo é demonstrado no painel web. | Execução local e documento de evidências. | RB11 |

---

## 8. Glossário

Termos de domínio conforme o [`GLOSSARY.md`](../GLOSSARY.md):

| Termo | Definição |
| :--- | :--- |
| **Usuário** | Pessoa autenticada no sistema que envia, consulta, edita e organiza exclusivamente os seus próprios **Documentos** e **Categorias**. |
| **Documento** | Unidade de conteúdo catalogada pelo **Usuário**, composta pelo texto extraído de um envio (texto colado, arquivo ou imagem) e pelos metadados gerados ou editados (**Resumo**, **Categoria**, **Categoria Sugerida**, **Tags** e **Status de Análise**). |
| **Categoria** | Classificação principal para agrupar **Documentos**, dividida em **Categorias Padrão** (globais e inalteráveis) e **Categorias Personalizadas** (criadas, editadas e excluídas exclusivamente pelo **Usuário** dono). |
| **Categoria Sugerida** | Nome de **Categoria** proposto automaticamente pela análise de IA quando o conteúdo não se encaixa nas opções existentes, sem criar uma nova **Categoria** automaticamente. |
| **Tags** | Palavras-chave curtas associadas a um **Documento** para facilitar buscas e filtros transversais. |
| **Status de Análise** | Estado do processamento inteligente de um **Documento**: `ANALISADO` (metadados gerados pela IA), `PENDENTE_IA` (salvo em contingência por indisponibilidade da IA) ou `REVISADO` (editado manualmente pelo **Usuário**). |
| **IA local** | Modelo de linguagem executado no container Ollama da própria instalação, sem envio de dados a terceiros. |
| **OCR** | *Optical Character Recognition* — reconhecimento de texto em imagens, realizado pelo Tesseract. |

---

> **Exportação para PDF:** os diagramas deste documento são blocos Mermaid. Para gerar o PDF, use a extensão *Markdown PDF* ou *Markdown Preview Enhanced* do VS Code, ou converta com `@mermaid-js/mermaid-cli` + `pandoc` (detalhes em [Diagramas, seção 6](./diagramas.md#6-exportação-para-pdf)).
