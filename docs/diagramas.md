# Diagramas do Sistema — Archive

> **Base:** `GLOSSARY.md`, `docs/brd.md`, `docs/ers.md` e ADRs `0001`–`0004`.

---

## 1. Diagrama de Casos de Uso

```mermaid
flowchart LR
    U((Usuário))
    IA((IA Local Ollama))

    subgraph Archive["Sistema Archive"]
        UC1([Registrar / Fazer Login JWT])
        UC2([Gerenciar Categorias Personalizadas])
        UC3([Listar Categorias Padrão e Personalizadas])
        UC4([Enviar Documento - Texto ou Arquivo])
        UC5([Extrair Texto Híbrido - PDFBox / OCR])
        UC6([Analisar Documento com IA Local])
        UC7([Consultar e Filtrar Documentos])
        UC8([Editar Documento Manualmente - REVISADO])
        UC9([Reanalisar Documento - PENDENTE_IA])
        UC10([Aceitar Categoria Sugerida])
        UC11([Excluir Documento])
    end

    U --> UC1
    U --> UC2
    U --> UC3
    U --> UC4
    U --> UC7
    U --> UC8
    U --> UC9
    U --> UC10
    U --> UC11

    UC4 -.->|inclui| UC5
    UC4 -.->|inclui| UC6
    UC9 -.->|inclui| UC6
    UC6 --> IA
```

---

## 2. Diagrama Entidade-Relacionamento (DER)

```mermaid
erDiagram
    USERS {
        BIGSERIAL id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR password
    }

    CATEGORIAS {
        BIGSERIAL id PK
        VARCHAR nome
        BOOLEAN padrao
        BIGINT usuario_id FK "NULL se padrao=true"
    }

    DOCUMENTOS {
        BIGSERIAL id PK
        BIGINT usuario_id FK
        BIGINT categoria_id FK
        VARCHAR titulo
        VARCHAR nome_arquivo_original
        VARCHAR tipo_entrada
        TEXT conteudo_extraido
        TEXT resumo
        VARCHAR categoria_sugerida
        VARCHAR tags
        VARCHAR status_analise "ANALISADO | PENDENTE_IA | REVISADO"
        TIMESTAMP criado_em
        TIMESTAMP atualizado_em
    }

    USERS ||--o{ CATEGORIAS : "possui personalizadas"
    USERS ||--o{ DOCUMENTOS : "cataloga"
    CATEGORIAS ||--o{ DOCUMENTOS : "classifica"
```

---

## 3. Diagrama de Classes (Domínio e Portas Principais)

```mermaid
classDiagram
    class User {
        +Long id
        +String name
        +String email
        +String password
    }

    class Categoria {
        +Long id
        +String nome
        +boolean padrao
        +User usuario
    }

    class Documento {
        +Long id
        +User usuario
        +Categoria categoria
        +String titulo
        +String nomeArquivoOriginal
        +String tipoEntrada
        +String conteudoExtraido
        +String resumo
        +String categoriaSugerida
        +String tags
        +StatusAnalise statusAnalise
        +LocalDateTime criadoEm
        +LocalDateTime atualizadoEm
    }

    class StatusAnalise {
        <<enumeration>>
        ANALISADO
        PENDENTE_IA
        REVISADO
    }

    class ExtratorTextoDocumento {
        <<interface>>
        +String extrair(MultipartFile arquivo)
    }

    class AnalisadorDocumentoIA {
        <<interface>>
        +ResultadoAnaliseIA analisar(String texto, String orientacao, List~String~ categorias)
    }

    User "1" --> "0..*" Categoria : cria personalizadas
    User "1" --> "0..*" Documento : possui
    Categoria "1" --> "0..*" Documento : agrupa
    Documento --> StatusAnalise
```

---

## 4. Diagrama de Sequência — Envio de Documento com Análise IA e Fallback

```mermaid
sequenceDiagram
    actor U as Usuário
    participant API as DocumentoController / Service
    participant EXT as ExtratorTextoDocumento
    participant IA as AnalisadorDocumentoIA (Ollama)
    participant DB as PostgreSQL

    U->>API: POST /api/documentos (arquivo e/ou texto, JWT)
    API->>API: Valida entrada e usuário autenticado

    alt Possui arquivo (.txt, .pdf, .png, .jpg)
        API->>EXT: extrair(arquivo)
        EXT-->>API: conteudoExtraido (PDFBox ou Tesseract OCR até 5 págs)
    else Apenas texto colado
        API->>API: Usa texto como conteudoExtraido
    end

    API->>DB: Busca Categorias (Padrão + Personalizadas do Usuário)
    DB-->>API: Lista de categorias válidas

    API->>IA: analisar(conteudoExtraido, orientacao, categorias)

    alt Ollama disponível e responde dentro do timeout
        IA-->>API: resumo, tags, categoriaEscolhida ou categoriaSugerida
        API->>DB: Salva Documento (statusAnalise = ANALISADO)
    else Ollama offline / erro / timeout
        IA-->>API: Falha / Timeout
        API->>API: Aplica fallback (categoria = Outros, resumo provisório)
        API->>DB: Salva Documento (statusAnalise = PENDENTE_IA)
    end

    API-->>U: 201 Created (DocumentoResponse)
```
