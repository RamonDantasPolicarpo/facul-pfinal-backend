package dev.ramondp.p1_spring_security.controller;

import dev.ramondp.p1_spring_security.service.ia.AnalisadorDocumentoIA;
import dev.ramondp.p1_spring_security.service.ia.ResultadoAnaliseIA;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentoIaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AnalisadorDocumentoIA analisadorDocumentoIA;

    private String registrarELogar(String prefix) throws Exception {
        String email = prefix + "-" + UUID.randomUUID() + "@archive.dev";
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"User IA\",\"email\":\"" + email + "\",\"password\":\"123\"}"))
                .andExpect(status().isCreated());

        MvcResult res = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"123\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void deveClassificarComIaSugerirCategoriaEAceitarSugestao() throws Exception {
        String token = registrarELogar("ia-ok");

        // Cenário 1: IA classifica em categoria existente usando orientação adicional do arquivo
        when(analisadorDocumentoIA.analisar(any(), eq("Focar em custos"), anyList()))
                .thenReturn(new ResultadoAnaliseIA(
                        "Nota fiscal de pagamento mensal.",
                        "Financeiro",
                        "",
                        List.of("nota", "pagamento")));

        MockMultipartFile txt = new MockMultipartFile(
                "arquivo", "nota.txt", "text/plain",
                "Valor total R$ 500,00 referente ao mês atual.".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/documentos")
                        .file(txt)
                        .param("texto", "Focar em custos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusAnalise").value("ANALISADO"))
                .andExpect(jsonPath("$.categoriaNome").value("Financeiro"))
                .andExpect(jsonPath("$.categoriaSugerida").isEmpty())
                .andExpect(jsonPath("$.tipoEntrada").value("ARQUIVO_COM_ORIENTACAO"));

        // Cenário 2: IA não encontra categoria existente e sugere "Imóveis"
        when(analisadorDocumentoIA.analisar(any(), any(), anyList()))
                .thenReturn(new ResultadoAnaliseIA(
                        "Laudo de vistoria de apartamento.",
                        "Outros",
                        "Imóveis",
                        List.of("vistoria", "apartamento")));

        MvcResult sugestaoRes = mockMvc.perform(multipart("/api/documentos")
                        .param("texto", "Vistoria completa de apartamento residencial")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusAnalise").value("ANALISADO"))
                .andExpect(jsonPath("$.categoriaNome").value("Outros"))
                .andExpect(jsonPath("$.categoriaSugerida").value("Imóveis"))
                .andReturn();

        long docId = objectMapper.readTree(sugestaoRes.getResponse().getContentAsString()).get("id").asLong();

        // Aceitar sugestão cria a categoria "Imóveis", vincula e muda para REVISADO
        mockMvc.perform(post("/api/documentos/" + docId + "/aceitar-sugestao")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoriaNome").value("Imóveis"))
                .andExpect(jsonPath("$.categoriaSugerida").isEmpty())
                .andExpect(jsonPath("$.statusAnalise").value("REVISADO"));

        // Chamar novamente sem sugestão pendente retorna 400
        mockMvc.perform(post("/api/documentos/" + docId + "/aceitar-sugestao")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveAplicarFallbackPendenteIaEReanalisarQuandoIaVoltar() throws Exception {
        String token = registrarELogar("ia-fallback");

        when(analisadorDocumentoIA.analisar(any(), any(), anyList()))
                .thenThrow(new RuntimeException("Ollama offline"));

        MvcResult res = mockMvc.perform(multipart("/api/documentos")
                        .param("texto", "Artigo científico sobre arquitetura de software")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusAnalise").value("PENDENTE_IA"))
                .andExpect(jsonPath("$.categoriaNome").value("Outros"))
                .andReturn();

        long docId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        // IA volta online e reanalisa
        doReturn(new ResultadoAnaliseIA(
                        "Artigo sobre arquitetura limpa.",
                        "Acadêmico",
                        null,
                        List.of("arquitetura", "artigo")))
                .when(analisadorDocumentoIA).analisar(any(), any(), anyList());

        mockMvc.perform(post("/api/documentos/" + docId + "/analisar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAnalise").value("ANALISADO"))
                .andExpect(jsonPath("$.categoriaNome").value("Acadêmico"))
                .andExpect(jsonPath("$.resumo").value("Artigo sobre arquitetura limpa."));
    }
}
