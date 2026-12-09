# Diagramas do Sistema — Archive

| Item | Descrição |
| :--- | :--- |
| **Projeto** | Archive — Catalogador Inteligente de Documentos com IA Local |
| **Documento** | Modelos e Diagramas (UML e DER) |
| **Versão** | 2.0 |
| **Data** | 09/12/2026 |
| **Base** | `GLOSSARY.md`, [BRD](./brd.md), [ERS](./ers.md), ADRs `0001`–`0004` e código-fonte em `src/main/java/dev/ramondp/p1_spring_security` |

Todos os diagramas foram elaborados em [Mermaid](https://mermaid.js.org/), que é renderizado nativamente pelo GitHub e pelas principais ferramentas de exportação para PDF (ver seção 6). Os nomes de classes, atributos, tabelas, colunas, rotas e estados refletem exatamente o código implementado.

## Sumário

1. [Diagrama de Casos de Uso](#1-diagrama-de-casos-de-uso)
2. [Diagrama de Classes](#2-diagrama-de-classes)
3. [Diagrama Entidade-Relacionamento (DER)](#3-diagrama-entidade-relacionamento-der)
4. [Diagramas de Sequência](#4-diagramas-de-sequência)
5. [Diagrama de Estados do Status de Análise](#5-diagrama-de-estados-do-status-de-análise)
6. [Exportação para PDF](#6-exportação-para-pdf)

---

## 1. Diagrama de Casos de Uso

O Mermaid não possui um tipo nativo de diagrama de casos de uso; por isso, a notação UML é representada com um `flowchart`: atores como círculos, casos de uso como elipses (formato *stadium*) dentro da fronteira do sistema e relacionamentos `«include»`/`«extend»` como setas tracejadas.

```mermaid
flowchart LR
    V(("Visitante<br/>(não autenticado)"))
    U(("Usuário"))
    IA(("IA Local<br/>(Ollama)"))
    OCR(("Tesseract OCR"))

    subgraph Archive["Sistema Archive"]
        direction TB
        UC01(["UC01 - Cadastrar Usuário"])
        UC02(["UC02 - Fazer login (JWT)"])
        UC03(["UC03 - Listar Categorias<br/>(Padrão + Personalizadas)"])
        UC04(["UC04 - Criar Categoria Personalizada"])
        UC05(["UC05 - Renomear Categoria Personalizada"])
        UC06(["UC06 - Excluir Categoria Personalizada"])
        UC07(["UC07 - Enviar Documento<br/>(texto e/ou arquivo)"])
        UC08(["UC08 - Extrair texto<br/>(UTF-8 / PDFBox / OCR)"])
        UC09(["UC09 - Analisar Documento com IA"])
        UC10(["UC10 - Aplicar contingência PENDENTE_IA"])
        UC11(["UC11 - Listar e filtrar Documentos"])
        UC12(["UC12 - Consultar Documento"])
        UC13(["UC13 - Editar Documento<br/>(REVISADO)"])
        UC14(["UC14 - Reanalisar Documento"])
        UC15(["UC15 - Aceitar Categoria Sugerida"])
        UC16(["UC16 - Excluir Documento"])
    end

    V --> UC01
    V --> UC02

    U --> UC03
    U --> UC04
    U --> UC05
    U --> UC06
    U --> UC07
    U --> UC11
    U --> UC12
    U --> UC13
    U --> UC14
    U --> UC15
    U --> UC16

    UC07 -.->|"«include»"| UC08
    UC07 -.->|"«include»"| UC09
    UC14 -.->|"«include»"| UC09
    UC10 -.->|"«extend»<br/>IA offline, erro ou timeout"| UC09

    UC08 --- OCR
    UC09 --- IA
```

**Descrição resumida dos casos de uso**

| ID | Caso de uso | Ator | Rota / componente | Requisito (ERS) |
| :--- | :--- | :--- | :--- | :--- |
| UC01 | Cadastrar Usuário | Visitante | `POST /auth/register` | RF01 |
| UC02 | Fazer login (JWT) | Visitante | `POST /auth/login` | RF02 |
| UC03 | Listar Categorias | Usuário | `GET /api/categorias` | RF03 |
| UC04 | Criar Categoria Personalizada | Usuário | `POST /api/categorias` | RF04 |
| UC05 | Renomear Categoria Personalizada | Usuário | `PUT /api/categorias/{id}` | RF05 |
| UC06 | Excluir Categoria Personalizada | Usuário | `DELETE /api/categorias/{id}` | RF06 |
| UC07 | Enviar Documento | Usuário | `POST /api/documentos` | RF07 |
| UC08 | Extrair texto | Sistema (Tesseract OCR) | `ExtratorTextoHibrido` | RF08 |
| UC09 | Analisar Documento com IA | Sistema (IA Local) | `OllamaAnalisadorDocumentoIA` | RF09 |
| UC10 | Aplicar contingência `PENDENTE_IA` | Sistema | `DocumentoService` | RF10 |
| UC11 | Listar e filtrar Documentos | Usuário | `GET /api/documentos` | RF11 |
| UC12 | Consultar Documento | Usuário | `GET /api/documentos/{id}` | RF12 |
| UC13 | Editar Documento | Usuário | `PUT /api/documentos/{id}` | RF13 |
| UC14 | Reanalisar Documento | Usuário | `POST /api/documentos/{id}/analisar` | RF15 |
| UC15 | Aceitar Categoria Sugerida | Usuário | `POST /api/documentos/{id}/aceitar-sugestao` | RF16 |
| UC16 | Excluir Documento | Usuário | `DELETE /api/documentos/{id}` | RF14 |

---

## 2. Diagrama de Classes

O diagrama apresenta as camadas reais da aplicação (pacote `dev.ramondp.p1_spring_security`): controllers REST, serviços de domínio, portas de integração (interfaces) com suas implementações, repositórios Spring Data JPA e entidades JPA. Os DTOs de entrada e saída aparecem na seção 2.2 para não poluir a visão principal.

### 2.1 Visão principal (camadas, entidades e portas)

```mermaid
classDiagram
    direction TB

    class User {
        <<Entity>>
        -long id
        -String name
        -String email
        -String password
        +getAuthorities() Collection
        +isEnabled() boolean
    }
    class UserDetails {
        <<interface>>
    }

    class Categoria {
        <<Entity>>
        -Long id
        -String nome
        -boolean padrao
        -User usuario
    }

    class Documento {
        <<Entity>>
        -Long id
        -User usuario
        -Categoria categoria
        -String titulo
        -String nomeArquivoOriginal
        -String tipoEntrada
        -String conteudoExtraido
        -String resumo
        -String categoriaSugerida
        -String tags
        -StatusAnalise statusAnalise
        -LocalDateTime criadoEm
        -LocalDateTime atualizadoEm
        ~prePersist() void
        ~preUpdate() void
    }

    class StatusAnalise {
        <<enumeration>>
        ANALISADO
        PENDENTE_IA
        REVISADO
    }

    class AuthController {
        <<RestController>>
        +login(LoginRequest) ResponseEntity~LoginResponse~
        +register(RegisterUserRequest) ResponseEntity~RegisterUserResponse~
    }
    class CategoriaController {
        <<RestController>>
        +listar(Authentication) ResponseEntity
        +criar(Authentication, CategoriaRequest) ResponseEntity
        +atualizar(Authentication, Long, CategoriaRequest) ResponseEntity
        +excluir(Authentication, Long) ResponseEntity
    }
    class DocumentoController {
        <<RestController>>
        +criar(Authentication, MultipartFile, String texto, String titulo, Long categoriaId) ResponseEntity
        +listar(Authentication, Long categoriaId, StatusAnalise, String q, int page, int size) ResponseEntity
        +buscarPorId(Authentication, Long) ResponseEntity
        +atualizar(Authentication, Long, DocumentoUpdateRequest) ResponseEntity
        +excluir(Authentication, Long) ResponseEntity
        +reanalisar(Authentication, Long) ResponseEntity
        +aceitarSugestao(Authentication, Long) ResponseEntity
    }

    class CategoriaService {
        <<Service>>
        +listarPorUsuario(Long usuarioId) List~CategoriaResponse~
        +criar(Long usuarioId, CategoriaRequest) CategoriaResponse
        +atualizar(Long usuarioId, Long categoriaId, CategoriaRequest) CategoriaResponse
        +excluir(Long usuarioId, Long categoriaId) void
        -buscarCategoriaEditavel(Long, Long, String) Categoria
        -validarNomeUnico(String, Long, Long) void
    }
    class DocumentoService {
        <<Service>>
        +criar(Long usuarioId, MultipartFile, String texto, String titulo, Long categoriaId) DocumentoResponse
        +reanalisar(Long usuarioId, Long id) DocumentoResponse
        +aceitarSugestao(Long usuarioId, Long id) DocumentoResponse
        +listar(Long usuarioId, Long categoriaId, StatusAnalise, String q, Pageable) Page~DocumentoResponse~
        +buscarPorId(Long usuarioId, Long id) DocumentoResponse
        +atualizar(Long usuarioId, Long id, DocumentoUpdateRequest) DocumentoResponse
        +excluir(Long usuarioId, Long id) void
        -aplicarAnaliseIA(Documento, Long, String orientacao, boolean manterCategoriaManual) void
        -gerarResumoProvisorio(String) String
        -normalizarTags(List~String~) String
    }

    class ExtratorTextoDocumento {
        <<interface>>
        +extrair(MultipartFile arquivo) String
    }
    class ExtratorTextoHibrido {
        <<Service>>
        -int MAX_PAGINAS_OCR = 5
        -float OCR_DPI = 150
        -int MIN_TEXTO_SELECIONAVEL = 30
        +extrair(MultipartFile arquivo) String
        -extrairDePdf(byte[]) String
        -extrairDeImagem(byte[], String) String
    }
    class OcrExecutor {
        <<interface>>
        +extrairTexto(Path imagemPath) String
    }
    class TesseractOcrExecutor {
        <<Component>>
        +extrairTexto(Path imagemPath) String
    }

    class AnalisadorDocumentoIA {
        <<interface>>
        +analisar(String conteudoExtraido, String orientacaoUsuario, List~String~ categoriasDisponiveis) ResultadoAnaliseIA
    }
    class OllamaAnalisadorDocumentoIA {
        <<Component>>
        -int MAX_CHARS_PROMPT = 3500
        -int NUM_CTX = 2048
        -RestClient restClient
        -String model
        +analisar(String, String, List~String~) ResultadoAnaliseIA
        -montarPrompt(String, String, List~String~) String
        -montarSchema() Map
    }
    class ResultadoAnaliseIA {
        <<record>>
        +String resumo
        +String categoriaEscolhida
        +String categoriaSugerida
        +List~String~ tags
    }

    class UserRepository {
        <<Repository>>
        +findUserByEmail(String) Optional~UserDetails~
    }
    class CategoriaRepository {
        <<Repository>>
        +findAllByPadraoTrueOrUsuarioIdOrderByPadraoDescNomeAsc(Long) List~Categoria~
        +findByPadraoTrueAndNomeIgnoreCase(String) Optional~Categoria~
        +existsByNomeIgnoreCaseAndPadraoTrue(String) boolean
        +existsByNomeIgnoreCaseAndUsuarioId(String, Long) boolean
        +existsByNomeIgnoreCaseAndUsuarioIdAndIdNot(String, Long, Long) boolean
    }
    class DocumentoRepository {
        <<Repository>>
        +findByIdAndUsuarioId(Long, Long) Optional~Documento~
        +existsByCategoriaId(Long) boolean
        +findAll(Specification, Pageable) Page~Documento~
    }

    UserDetails <|.. User
    User "1" <-- "0..*" Categoria : usuario (nulo se padrao)
    User "1" <-- "0..*" Documento : usuario
    Categoria "1" <-- "0..*" Documento : categoria
    Documento --> StatusAnalise

    AuthController --> UserRepository
    CategoriaController --> CategoriaService
    DocumentoController --> DocumentoService

    CategoriaService --> CategoriaRepository
    CategoriaService --> DocumentoRepository
    CategoriaService --> UserRepository

    DocumentoService --> DocumentoRepository
    DocumentoService --> CategoriaRepository
    DocumentoService --> UserRepository
    DocumentoService --> ExtratorTextoDocumento
    DocumentoService --> AnalisadorDocumentoIA

    ExtratorTextoDocumento <|.. ExtratorTextoHibrido
    ExtratorTextoHibrido --> OcrExecutor
    OcrExecutor <|.. TesseractOcrExecutor
    AnalisadorDocumentoIA <|.. OllamaAnalisadorDocumentoIA
    AnalisadorDocumentoIA ..> ResultadoAnaliseIA : retorna
```

### 2.2 DTOs, segurança e tratamento de erros

```mermaid
classDiagram
    direction LR

    class RegisterUserRequest {
        <<record>>
        +String name
        +String email
        +String password
    }
    class LoginRequest {
        <<record>>
        +String email
        +String password
    }
    class LoginResponse {
        <<record>>
        +String token
    }
    class RegisterUserResponse {
        <<record>>
        +String name
        +String email
    }
    class CategoriaRequest {
        <<record>>
        +String nome
    }
    class CategoriaResponse {
        <<record>>
        +Long id
        +String nome
        +boolean padrao
        +from(Categoria)$ CategoriaResponse
    }
    class DocumentoUpdateRequest {
        <<record>>
        +String titulo
        +String resumo
        +Long categoriaId
        +List~String~ tags
    }
    class DocumentoResponse {
        <<record>>
        +Long id
        +String titulo
        +String nomeArquivoOriginal
        +String tipoEntrada
        +String conteudoExtraido
        +String resumo
        +Long categoriaId
        +String categoriaNome
        +String categoriaSugerida
        +List~String~ tags
        +StatusAnalise statusAnalise
        +LocalDateTime criadoEm
        +LocalDateTime atualizadoEm
        +from(Documento)$ DocumentoResponse
    }

    class SecurityFilter {
        <<Component>>
        #doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
    }
    class TokenConfig {
        <<Component>>
        +genereteToken(User) String
        +validateToken(String) Optional~JWTUserData~
    }
    class JWTUserData {
        <<record>>
        +Long userId
        +String email
    }
    class GlobalExceptionHandler {
        <<RestControllerAdvice>>
    }
    class ApiErrorResponse {
        <<record>>
        +Instant timestamp
        +int status
        +String error
        +String message
        +String path
        +List~String~ details
    }
    class BadRequestException
    class ForbiddenOperationException
    class ResourceNotFoundException
    class BusinessConflictException

    SecurityFilter --> TokenConfig
    TokenConfig ..> JWTUserData
    GlobalExceptionHandler ..> ApiErrorResponse : produz
    GlobalExceptionHandler ..> BadRequestException : 400
    GlobalExceptionHandler ..> ForbiddenOperationException : 403
    GlobalExceptionHandler ..> ResourceNotFoundException : 404
    GlobalExceptionHandler ..> BusinessConflictException : 409
```

---

## 3. Diagrama Entidade-Relacionamento (DER)

Modelo físico gerado pelas migrations Flyway `V1__create_table_user.sql`, `V2__create_table_categorias.sql` e `V3__create_table_documentos.sql` (PostgreSQL 16).

```mermaid
erDiagram
    USERS {
        BIGSERIAL id PK
        VARCHAR name "255, NOT NULL"
        VARCHAR email UK "255, NOT NULL"
        VARCHAR password "255, NOT NULL, hash BCrypt"
    }

    CATEGORIAS {
        BIGSERIAL id PK
        VARCHAR nome "100, NOT NULL"
        BOOLEAN padrao "NOT NULL, DEFAULT FALSE"
        BIGINT usuario_id FK "NULL quando padrao = TRUE"
    }

    DOCUMENTOS {
        BIGSERIAL id PK
        BIGINT usuario_id FK "NOT NULL"
        BIGINT categoria_id FK "NOT NULL"
        VARCHAR titulo "200, NOT NULL"
        VARCHAR nome_arquivo_original "255, NULL para texto colado"
        VARCHAR tipo_entrada "30, TEXTO | ARQUIVO | ARQUIVO_COM_ORIENTACAO"
        TEXT conteudo_extraido "NOT NULL"
        TEXT resumo
        VARCHAR categoria_sugerida "100"
        VARCHAR tags "500, separadas por virgula"
        VARCHAR status_analise "30, ANALISADO | PENDENTE_IA | REVISADO"
        TIMESTAMP criado_em "NOT NULL"
        TIMESTAMP atualizado_em "NOT NULL"
    }

    USERS ||--o{ CATEGORIAS : "possui (Personalizadas)"
    USERS ||--o{ DOCUMENTOS : "cataloga"
    CATEGORIAS ||--o{ DOCUMENTOS : "classifica"
```

**Observações do modelo**

| Elemento | Regra |
| :--- | :--- |
| `categorias.usuario_id` | `NULL` nas 6 **Categorias Padrão** inseridas pela migration V2 (`Financeiro`, `Acadêmico`, `Contrato`, `Pessoal`, `Técnico`, `Outros`); preenchido em toda **Categoria Personalizada**. `ON DELETE CASCADE` para `users`. |
| Unicidade do nome da **Categoria** | Garantida na camada de serviço (`CategoriaService.validarNomeUnico`), sem diferenciar maiúsculas/minúsculas: o nome não pode repetir uma **Categoria Padrão** nem outra **Categoria Personalizada** do mesmo **Usuário**. |
| `documentos.usuario_id` | `ON DELETE CASCADE` para `users`; todas as consultas filtram por este campo (isolamento por **Usuário**). |
| `documentos.categoria_id` | Sem cascata: a exclusão de uma **Categoria** com **Documentos** vinculados é bloqueada pela aplicação (`409 Conflict`). |
| `documentos.tags` | **Tags** persistidas como texto simples separado por vírgula (máx. 500 caracteres) e devolvidas na API como lista (`List<String>`). |
| Arquivo original | Não é persistido (ADR-0001): apenas `nome_arquivo_original` e `conteudo_extraido`. |

---

## 4. Diagramas de Sequência

### 4.1 Envio de Documento com análise por IA e contingência `PENDENTE_IA`

Fluxo de `POST /api/documentos` (`multipart/form-data`). Os nomes de métodos correspondem a `DocumentoController`, `DocumentoService`, `ExtratorTextoHibrido`, `TesseractOcrExecutor` e `OllamaAnalisadorDocumentoIA`.

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuário
    participant F as SecurityFilter
    participant C as DocumentoController
    participant S as DocumentoService
    participant E as ExtratorTextoHibrido
    participant O as TesseractOcrExecutor
    participant IA as OllamaAnalisadorDocumentoIA
    participant OL as Ollama (container)
    participant DB as PostgreSQL

    U->>F: POST /api/documentos (arquivo?, texto?, titulo?, categoriaId?) + Bearer JWT
    F->>F: TokenConfig.validateToken(token)
    alt JWT ausente ou inválido
        F-->>U: 401 Unauthorized
    end
    F->>C: criar(authentication, arquivo, texto, titulo, categoriaId)
    C->>S: criar(usuarioId, arquivo, texto, titulo, categoriaId)

    alt arquivo e texto vazios
        S-->>U: 400 Bad Request ("Informe um texto ou envie um arquivo")
    end

    S->>DB: resolverCategoria(usuarioId, categoriaId)
    Note over S,DB: sem categoriaId usa a Categoria Padrão "Outros"<br/>categoriaId de outro Usuário gera 404

    alt envio com arquivo (.txt, .pdf, .png, .jpg)
        S->>E: extrair(arquivo)
        alt .txt
            E->>E: lê bytes em UTF-8
        else .pdf
            E->>E: PDFTextStripper (Apache PDFBox)
            opt texto selecionável com menos de 30 caracteres (PDF escaneado)
                loop até as 5 primeiras páginas (150 DPI)
                    E->>O: extrairTexto(imagemDaPagina)
                    O-->>E: texto OCR (por+eng)
                end
            end
        else .png ou .jpg
            E->>O: extrairTexto(imagem)
            O-->>E: texto OCR (por+eng)
        else formato não suportado ou sem texto extraível
            E-->>U: 400 Bad Request
        end
        E-->>S: conteudoExtraido
        Note over S: com texto informado, tipoEntrada = ARQUIVO_COM_ORIENTACAO<br/>e o texto vira orientação para a IA. Sem texto, tipoEntrada = ARQUIVO
    else apenas texto colado
        S->>S: conteudoExtraido = texto, tipoEntrada = TEXTO
    end

    S->>S: resolverTitulo(titulo, nomeArquivo, conteudo)
    S->>DB: findAllByPadraoTrueOrUsuarioIdOrderByPadraoDescNomeAsc(usuarioId)
    DB-->>S: Categorias Padrão + Personalizadas do Usuário

    S->>IA: analisar(conteudoExtraido, orientacao, nomesCategorias)
    IA->>IA: trunca texto em 3500 caracteres e monta prompt + JSON Schema
    IA->>OL: POST /api/generate (stream=false, num_ctx=2048, format=schema)

    alt Ollama responde dentro do timeout (30 s) com JSON válido
        OL-->>IA: response (JSON)
        IA-->>S: ResultadoAnaliseIA(resumo, categoriaEscolhida, categoriaSugerida, tags)
        S->>S: aplica Resumo e Tags
        alt categoriaId não informado no envio
            S->>S: vincula categoriaEscolhida (ou "Outros" se inválida)
            opt categoriaEscolhida = "Outros" e categoriaSugerida inédita
                S->>S: preenche categoriaSugerida (sem criar Categoria)
            end
        else categoriaId informado pelo Usuário
            S->>S: mantém Categoria manual e limpa categoriaSugerida
        end
        S->>S: statusAnalise = ANALISADO
    else Ollama offline, erro HTTP, timeout ou JSON inválido
        OL--xIA: falha
        IA--xS: Exception
        S->>S: fallback: Categoria "Outros" (se não houver Categoria manual)
        S->>S: resumo provisório = primeiros 200 caracteres do texto
        S->>S: categoriaSugerida = null, statusAnalise = PENDENTE_IA
    end

    S->>DB: documentoRepository.save(documento)
    DB-->>S: Documento persistido (criadoEm, atualizadoEm)
    S-->>C: DocumentoResponse
    C-->>U: 201 Created (DocumentoResponse)
```

### 4.2 Reanálise de Documento em `PENDENTE_IA`

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuário
    participant C as DocumentoController
    participant S as DocumentoService
    participant IA as OllamaAnalisadorDocumentoIA
    participant DB as PostgreSQL

    U->>C: POST /api/documentos/{id}/analisar (Bearer JWT)
    C->>S: reanalisar(usuarioId, id)
    S->>DB: findByIdAndUsuarioId(id, usuarioId)
    alt Documento inexistente ou de outro Usuário
        DB-->>S: vazio
        S-->>U: 404 Not Found
    end
    DB-->>S: Documento
    S->>DB: Categorias disponíveis do Usuário
    S->>IA: analisar(conteudoExtraido, null, categorias)
    alt IA disponível
        IA-->>S: ResultadoAnaliseIA
        S->>S: atualiza Resumo, Tags, Categoria e Categoria Sugerida
        S->>S: statusAnalise = ANALISADO
    else IA indisponível
        IA--xS: Exception
        S->>S: Categoria "Outros", resumo provisório, statusAnalise = PENDENTE_IA
    end
    S->>DB: save(documento)
    C-->>U: 200 OK (DocumentoResponse)
```

### 4.3 Aceite da Categoria Sugerida

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuário
    participant C as DocumentoController
    participant S as DocumentoService
    participant DB as PostgreSQL

    U->>C: POST /api/documentos/{id}/aceitar-sugestao (Bearer JWT)
    C->>S: aceitarSugestao(usuarioId, id)
    S->>DB: findByIdAndUsuarioId(id, usuarioId)
    DB-->>S: Documento (404 se não pertencer ao Usuário)
    alt categoriaSugerida vazia
        S-->>U: 400 Bad Request ("Este documento não possui categoria sugerida")
    end
    S->>DB: Categorias disponíveis do Usuário
    alt já existe Categoria com o mesmo nome (ignorando maiúsculas)
        S->>S: reutiliza a Categoria existente
    else nome inédito
        S->>DB: save(nova Categoria Personalizada, padrao = false)
    end
    S->>S: vincula Categoria, categoriaSugerida = null, statusAnalise = REVISADO
    S->>DB: save(documento)
    C-->>U: 200 OK (DocumentoResponse)
```

---

## 5. Diagrama de Estados do Status de Análise

```mermaid
stateDiagram-v2
    [*] --> ANALISADO : envio com IA disponível
    [*] --> PENDENTE_IA : envio com IA offline, erro ou timeout

    PENDENTE_IA --> ANALISADO : reanalisar com IA disponível
    PENDENTE_IA --> PENDENTE_IA : reanalisar com IA indisponível
    ANALISADO --> ANALISADO : reanalisar com IA disponível
    ANALISADO --> PENDENTE_IA : reanalisar com IA indisponível
    REVISADO --> ANALISADO : reanalisar com IA disponível
    REVISADO --> PENDENTE_IA : reanalisar com IA indisponível

    ANALISADO --> REVISADO : edição manual ou aceite da Categoria Sugerida
    PENDENTE_IA --> REVISADO : edição manual
    REVISADO --> REVISADO : edição manual

    ANALISADO --> [*] : exclusão
    PENDENTE_IA --> [*] : exclusão
    REVISADO --> [*] : exclusão
```

---

## 6. Exportação para PDF

Os diagramas são renderizados automaticamente na visualização do GitHub. Para gerar o PDF entregue à disciplina, há duas opções equivalentes:

1. **VS Code:** abrir o arquivo com a extensão *Markdown PDF* (ou *Markdown Preview Enhanced*, que renderiza Mermaid) e usar o comando *Export (pdf)*.
2. **Linha de comando:** `npx @mermaid-js/mermaid-cli -i docs/diagramas.md -o diagramas-render.md` (converte os blocos Mermaid em SVG) seguido de `pandoc diagramas-render.md -o diagramas.pdf`.
