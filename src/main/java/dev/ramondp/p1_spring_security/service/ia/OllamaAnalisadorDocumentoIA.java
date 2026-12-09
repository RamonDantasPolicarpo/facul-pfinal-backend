package dev.ramondp.p1_spring_security.service.ia;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class OllamaAnalisadorDocumentoIA implements AnalisadorDocumentoIA {

    private static final int MAX_CHARS_PROMPT = 3500;
    private static final int NUM_CTX = 2048;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String model;

    public OllamaAnalisadorDocumentoIA(
            @Value("${archive.ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${archive.ollama.model:qwen2.5:1.5b}") String model,
            @Value("${archive.ollama.timeout-seconds:30}") long timeoutSeconds,
            ObjectMapper objectMapper) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.objectMapper = objectMapper;
        this.model = model;
    }

    @Override
    public ResultadoAnaliseIA analisar(
            String conteudoExtraido,
            String orientacaoUsuario,
            List<String> categoriasDisponiveis) {
        String textoTruncado = conteudoExtraido.length() > MAX_CHARS_PROMPT
                ? conteudoExtraido.substring(0, MAX_CHARS_PROMPT)
                : conteudoExtraido;

        String prompt = montarPrompt(textoTruncado, orientacaoUsuario, categoriasDisponiveis);

        Map<String, Object> payload = Map.of(
                "model", model,
                "prompt", prompt,
                "stream", false,
                "options", Map.of("num_ctx", NUM_CTX),
                "format", montarSchema()
        );

        String rawResponse = restClient.post()
                .uri("/api/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(String.class);

        if (rawResponse == null || rawResponse.isBlank()) {
            throw new IllegalStateException("Resposta vazia do serviço Ollama");
        }

        JsonNode root = objectMapper.readTree(rawResponse);
        String jsonConteudo = root.path("response").asText();
        if (jsonConteudo == null || jsonConteudo.isBlank()) {
            throw new IllegalStateException("Campo 'response' ausente na resposta do Ollama");
        }

        return objectMapper.readValue(jsonConteudo, ResultadoAnaliseIA.class);
    }

    private String montarPrompt(String texto, String orientacao, List<String> categorias) {
        String listaCategorias = String.join(", ", categorias);
        String blocoOrientacao = (orientacao != null && !orientacao.isBlank())
                ? "\nOrientação adicional do usuário: " + orientacao.trim() + "\n"
                : "";

        return """
                Você é um assistente de catalogação de documentos em português.
                Analise o documento abaixo e retorne APENAS um JSON válido seguindo o schema.

                Regras:
                1. "resumo": resumo objetivo do conteúdo em 2 a 3 frases em português.
                2. "categoriaEscolhida": escolha exatamente uma das categorias existentes: [%s].
                3. "categoriaSugerida": preencha com um nome curto de nova categoria SOMENTE se NENHUMA das categorias existentes se adequar bem (nesse caso use "Outros" em categoriaEscolhida). Caso alguma existente sirva, retorne null ou string vazia "".
                4. "tags": lista de 2 a 5 palavras-chave curtas.
                %s
                Conteúdo do documento:
                %s
                """.formatted(listaCategorias, blocoOrientacao, texto);
    }

    private Map<String, Object> montarSchema() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "resumo", Map.of("type", "string"),
                        "categoriaEscolhida", Map.of("type", "string"),
                        "categoriaSugerida", Map.of("type", "string"),
                        "tags", Map.of(
                                "type", "array",
                                "items", Map.of("type", "string")
                        )
                ),
                "required", List.of("resumo", "categoriaEscolhida", "categoriaSugerida", "tags")
        );
    }
}
