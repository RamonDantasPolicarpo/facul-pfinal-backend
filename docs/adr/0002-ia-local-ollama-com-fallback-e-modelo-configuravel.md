# Usar Ollama local em container isolado com modelo configurável e fallback gracioso

Toda a inteligência de resumo, categorização e geração de tags roda localmente via Ollama em container Docker separado (`http://ollama:11434`), com o modelo definido por variável de ambiente (`OLLAMA_MODEL`, ex: `qwen2.5:1.5b` ou `llama3.2:1b`/`3b`) e fallback automático caso o serviço esteja offline ou dê timeout.

## Considered Options

- **APIs de IA na nuvem (OpenAI/Gemini)**: descartado pela proposta do projeto de rodar IA 100% local, sem custos de chave de API ou dependência de internet na apresentação.
- **Vision LLM local para ler imagens diretamente**: descartado por exigir muito mais RAM e tempo de inferência em PCs sem GPU dedicada.

## Consequences

- A API nunca falha ao salvar um documento se a IA estiver desligada ou lenta: em caso de erro/timeout, o **Documento** é persistido com `statusAnalise = PENDENTE_IA` e pode ser reprocessado depois via `POST /api/documentos/{id}/analisar`.
- Em PCs mais fracos (sem GPU), é possível trocar para um modelo menor (`1B`–`1.5B`) apenas ajustando a variável de ambiente, mantendo `num_ctx` reduzido (ex: `2048`) e truncando o texto enviado para economizar memória e tempo de CPU.
