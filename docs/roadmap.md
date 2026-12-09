# Roadmap do Projeto Final — Desenvolvimento Back-End

> **Prazo de apresentação:** 09/12/2026 (amanhã).

## Fase 1 — Alinhamento e Planejamento
- [x] Levantamento das orientações da disciplina (`doc-pfinal-orientacoes`, `doc-brd-orientacoes.md`, `doc-ers-orientacoes.md`)
- [x] Definição da arquitetura, domínio (`GLOSSARY.md`) e decisões técnicas (`docs/adr/`)
- [ ] Alinhar ideia, nome do projeto e divisão de tarefas com o parceiro de dupla

## Fase 2 — Infraestrutura e Base do Backend
- [ ] Inicializar projeto Spring Boot (Java 21) reaproveitando Auth/JWT/Flyway do `estudo-spring-security`
- [ ] Configurar `docker-compose.yml` com PostgreSQL 16 + Ollama (containers isolados)
- [ ] Configurar `Dockerfile` da API com `tesseract-ocr` e `tesseract-ocr-por`
- [ ] Criar migrations Flyway (`Usuario`, `Categoria` + seed inicial, `Documento`)

## Fase 3 — Funcionalidades Principais
- [ ] CRUD completo de `Categoria` (isolado por `Usuario`)
- [ ] CRUD completo de `Documento` + busca/filtros (isolado por `Usuario`)
- [ ] Serviço de extração híbrida (texto / `.txt` / `.pdf` via PDFBox / imagens e PDF escaneado via Tesseract OCR)
- [ ] Serviço de análise com IA local (Ollama `RestClient` + JSON Schema + fallback `PENDENTE_IA` + endpoint de reanálise)
- [ ] Tratamento global de exceções (`@RestControllerAdvice`) e Swagger/OpenAPI documentado

## Fase 4 — Front-end, Testes e Validação
- [ ] Front-end estático (`static/`) com tela de Login/Cadastro e painel CRUD + upload
- [ ] Implementar pelo menos 5 casos de testes automatizados (unitários + integração `MockMvc`)
- [ ] Subir tudo com `docker compose up` e validar fluxo completo (inclusive fallback com IA desligada)

## Fase 5 — Documentação Formal e Entrega
- [ ] Elaborar **BRD** seguindo `doc-brd-orientacoes.md` e exportar em **PDF**
- [ ] Elaborar **ERS** seguindo `doc-ers-orientacoes.md` e exportar em **PDF**
- [ ] Criar diagramas (Casos de Uso, Classes, DER, Sequência / Fluxo)
- [ ] Montar **Documento de Evidências** profissional (cabeçalho, rodapé, cronograma, divisão de tarefas, prints da API/Swagger/testes/telas)
- [ ] Atualizar `README.md` com instruções de uso e preparar roteiro da apresentação em sala
