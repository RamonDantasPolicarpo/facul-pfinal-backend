# Archive — Catalogador Inteligente de Documentos

Domínio responsável por receber, extrair conteúdo textual, analisar com IA local e catalogar documentos pessoais ou operacionais de cada usuário autenticado.

## Language

**Usuário**:
Pessoa autenticada no sistema que envia, consulta, edita e organiza exclusivamente os seus próprios **Documentos** e **Categorias**.
_Avoid_: Cliente, conta, perfil

**Documento**:
Unidade de conteúdo catalogada pelo **Usuário**, composta pelo texto extraído de um envio (texto colado, arquivo ou imagem) e pelos metadados gerados ou editados (**Resumo**, **Categoria**, **Categoria Sugerida**, **Tags** e **Status de Análise**).
_Avoid_: Arquivo, anexo, nota

**Categoria**:
Classificação principal para agrupar **Documentos**, dividida em **Categorias Padrão** (globais e inalteráveis do sistema, garantindo opções mínimas para a IA e fallback) e **Categorias Personalizadas** (criadas, editadas e excluídas exclusivamente pelo **Usuário** dono).
_Avoid_: Pasta, diretório, grupo

**Categoria Sugerida**:
Nome de **Categoria** proposto automaticamente pela análise de IA quando o conteúdo não se encaixa bem nas opções existentes, sem criar uma nova **Categoria** automaticamente.
_Avoid_: Categoria automática, tag principal

**Tags**:
Palavras-chave curtas associadas a um **Documento** para facilitar buscas e filtros transversais.
_Avoid_: Etiquetas, labels, metadados

**Status de Análise**:
Estado do processamento inteligente de um **Documento**: `ANALISADO` (metadados gerados pela IA), `PENDENTE_IA` (salvo em contingência por indisponibilidade da IA) ou `REVISADO` (editado manualmente pelo **Usuário**).
_Avoid_: Status de upload, estado do arquivo
