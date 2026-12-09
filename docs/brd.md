# BRD — Business Requirements Document (Archive)

> **Projeto:** Archive — Catalogador Inteligente de Documentos com IA Local  
> **Base:** `doc-brd-orientacoes.md`, `GLOSSARY.md` e Spec #1

---

## 1. Introdução

### 1.1 Objetivo do Documento
Este Documento de Requisitos de Negócio (BRD) define os objetivos estratégicos, stakeholders, requisitos e regras de negócio do sistema **Archive**, servindo de referência direta para a Especificação de Requisitos de Software (`docs/ers.md`) e para a implementação técnica.

### 1.2 Escopo do Projeto
O **Archive** abrange o recebimento de documentos via texto colado ou upload de arquivos (`.txt`, `.pdf`, `.png`, `.jpg` de até 25 MB), a extração automática do conteúdo textual (incluindo OCR para imagens e PDFs escaneados), a análise por Inteligência Artificial local (Ollama) para geração de **Resumo**, **Tags** e classificação em **Categoria**, além de um painel web simples para demonstração e uma API REST documentada com Swagger.

Ficam fora do escopo do MVP: armazenamento dos arquivos binários originais em disco/bucket (ADR-0001), compartilhamento de documentos entre usuários diferentes e integração em produção com provedores de IA em nuvem (mantendo apenas o ponto de extensão para evolução futura).

### 1.3 Problema ou Oportunidade de Negócio
Pessoas físicas, estudantes e profissionais lidam diariamente com comprovantes, contratos, materiais acadêmicos e imagens digitalizadas dispersos sem padronização. A catalogação manual consome tempo para ler, resumir e classificar cada item, enquanto ferramentas baseadas em nuvem expõem dados sensíveis a servidores externos e dependem de conectividade/custos de API. O **Archive** resolve esse problema automatizando resumo, classificação e indexação textual 100% em ambiente local, com fallback garantido caso a IA esteja indisponível.

---

## 2. Objetivos de Negócio

- **ON01 — Reduzir o tempo de catalogação:** Automatizar a extração de texto, geração de resumo, atribuição de tags e classificação inicial de documentos enviados pelo **Usuário**.
- **ON02 — Garantir privacidade e autonomia operacional:** Processar toda a análise inteligente localmente via container Ollama, sem envio de conteúdo para APIs externas pagas.
- **ON03 — Assegurar disponibilidade contínua do cadastro:** Permitir que o **Usuário** nunca perca um envio quando a IA local estiver offline ou lenta, salvando o **Documento** em estado `PENDENTE_IA` para reanálise posterior.
- **ON04 — Manter organização consistente sob controle do Usuário:** Evitar proliferação desordenada de categorias pela IA usando **Categorias Padrão** globais e sugerindo novas categorias apenas quando necessário, aguardando aprovação explícita do **Usuário**.

---

## 3. Stakeholders

| Stakeholder | Papel / Interesse | Responsabilidades |
| :--- | :--- | :--- |
| **Usuário Final** | Pessoa autenticada que envia, consulta, edita e organiza seus **Documentos** e **Categorias Personalizadas** | Realizar login, enviar textos/arquivos, revisar metadados e aceitar ou ajustar classificações |
| **Equipe de Desenvolvimento (Dupla)** | Ramon Dantas Policarpo e João | Modelar domínio, implementar API REST/Docker/IA/OCR, construir painel demo, testar e documentar |
| **Professor Avaliador (Daniel Lim-Apo)** | Avaliador da disciplina de Desenvolvimento Back-End | Avaliar aderência aos requisitos técnicos, documentação (BRD, ERS, Diagramas, Evidências) e apresentação |

---

## 4. Requisitos de Negócio

- **RB01 — Acesso Autenticado e Isolado:** O sistema deve autenticar cada **Usuário** e garantir que seus **Documentos** e **Categorias Personalizadas** sejam acessíveis exclusivamente pelo respectivo dono.
- **RB02 — Catalogação Unificada de Conteúdo:** O sistema deve permitir o envio de **Documentos** tanto por texto colado quanto por arquivos (`.txt`, `.pdf`, `.png`, `.jpg`), extraindo o texto automaticamente para consulta futura.
- **RB03 — Classificação e Sumarização Assistida por IA Local:** O sistema deve utilizar IA local para gerar **Resumo**, **Tags** e associar uma **Categoria** existente, podendo sugerir uma nova **Categoria Sugerida** apenas quando nenhuma existente atender.
- **RB04 — Resiliência Operacional (Contingência):** O sistema deve concluir o salvamento de qualquer **Documento** mesmo em caso de falha ou indisponibilidade da IA local, marcando-o para processamento posterior.
- **RB05 — Controle Manual e Curadoria:** O **Usuário** deve poder revisar manualmente qualquer metadado gerado pela IA, aceitar ou ignorar uma **Categoria Sugerida** e solicitar reanálise sob demanda.
- **RB06 — Gestão de Categorias:** O sistema deve disponibilizar **Categorias Padrão** imutáveis para todos os usuários e permitir o gerenciamento de **Categorias Personalizadas** por cada **Usuário**.

---

## 5. Regras de Negócio

- **RN01 — Isolamento Estrito por Usuário:** Cada **Usuário** só pode visualizar, editar, reanalisar e excluir os próprios **Documentos** e suas **Categorias Personalizadas**. Tentativas de acesso a recursos de terceiros devem ser negadas.
- **RN02 — Categorias Padrão Globais e Inalteráveis:** O sistema disponibiliza 6 **Categorias Padrão** globais (`Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`) visíveis a todos os usuários. Ninguém pode editá-las ou excluí-las, garantindo opções mínimas para a IA e um destino seguro de fallback.
- **RN03 — Sugestão sem Criação Automática:** A IA recebe todas as **Categorias** disponíveis para o **Usuário** (Padrão + Personalizadas) e deve escolher uma delas. Somente se nenhuma se adequar, vincula o **Documento** a `Outros` e preenche `Categoria Sugerida` sem criar registro novo automaticamente no banco.
- **RN04 — Fallback para `PENDENTE_IA`:** Se a IA local estiver offline, retornar erro ou exceder o timeout, o **Documento** é salvo com `Status de Análise = PENDENTE_IA`, categoria `Outros` e resumo provisório (trecho inicial do texto extraído).
- **RN05 — Extração Híbrida e Orientação Opcional:** No envio unificado (`arquivo` e/ou `texto`), arquivos `.pdf` sem camada de texto e imagens acionam OCR automaticamente (limitado às 5 primeiras páginas do PDF). Quando `arquivo` e `texto` são enviados juntos, o `texto` atua como orientação adicional para a análise de IA.
- **RN06 — Persistência Sem Binário no MVP:** Apenas o texto extraído e os metadados do **Documento** são armazenados no banco de dados (sem guardar o arquivo binário original).
- **RN07 — Bloqueio de Exclusão de Categoria em Uso:** Uma **Categoria Personalizada** que possua qualquer **Documento** vinculado não pode ser excluída (`409 Conflict`), evitando perda acidental de classificação.
- **RN08 — Rastreamento de Revisão Manual:** Toda edição manual de metadados pelo **Usuário** atualiza o `Status de Análise` do **Documento** para `REVISADO`.

---

## 6. Fluxos de Processo

```mermaid
flowchart TD
    A[Usuário envia arquivo e/ou texto] --> B{Possui arquivo?}
    B -- Não --> C[Usa texto colado como conteúdo]
    B -- Sim --> D[Extrai texto via UTF-8 / PDFBox]
    D --> E{Texto suficiente?}
    E -- Sim --> F[Usa texto extraído + orientação opcional]
    E -- Não --> G[Aciona Tesseract OCR até 5 páginas]
    G --> F
    C --> H[Envia para IA Local Ollama]
    F --> H
    H --> I{IA respondeu no prazo?}
    I -- Sim --> J[Salva ANALISADO com Resumo, Tags e Categoria ou Categoria Sugerida]
    I -- Não --> K[Salva PENDENTE_IA com categoria Outros e resumo provisório]
```

---

## 7. Critérios de Sucesso

- **CS01:** 100% dos envios válidos (texto, `.txt`, `.pdf` ou imagem até 25 MB) resultam em **Documento** catalogado com texto extraído pesquisável, mesmo com o container da IA desligado.
- **CS02:** Com a IA local ativa, o sistema preenche automaticamente **Resumo**, **Tags** e **Categoria** (ou **Categoria Sugerida** quando aplicável) sem criar categorias duplicadas ou não autorizadas.
- **CS03:** Nenhum **Usuário** consegue listar, alterar ou excluir **Documentos** ou **Categorias Personalizadas** de outro **Usuário**.
- **CS04:** Toda a aplicação sobe com `docker compose up`, possui documentação Swagger funcional, pelo menos 5 testes automatizados passando e fluxo demonstrável via painel web.
