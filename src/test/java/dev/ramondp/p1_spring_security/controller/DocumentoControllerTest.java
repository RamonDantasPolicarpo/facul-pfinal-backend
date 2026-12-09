package dev.ramondp.p1_spring_security.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registrarELogar(String prefix) throws Exception {
        String email = prefix + "-" + UUID.randomUUID() + "@archive.dev";
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"User\",\"email\":\"" + email + "\",\"password\":\"123\"}"))
                .andExpect(status().isCreated());

        MvcResult res = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"123\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void deveExecutarCrudFiltrosIsolamentoEBloqueioDeCategoriaEmUso() throws Exception {
        String tokenA = registrarELogar("doc-a");
        String tokenB = registrarELogar("doc-b");

        // Envio vazio retorna 400
        mockMvc.perform(multipart("/api/documentos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // Cria categoria personalizada para Usuário A
        MvcResult catRes = mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Projetos\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long catId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        // Cria documento via texto colado vinculado à categoria personalizada
        MvcResult docRes = mockMvc.perform(multipart("/api/documentos")
                        .param("texto", "Especificação de arquitetura do projeto Archive com Spring Boot")
                        .param("titulo", "Arquitetura Archive")
                        .param("categoriaId", String.valueOf(catId))
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Arquitetura Archive"))
                .andExpect(jsonPath("$.categoriaNome").value("Projetos"))
                .andExpect(jsonPath("$.statusAnalise").value("PENDENTE_IA"))
                .andReturn();

        long docId = objectMapper.readTree(docRes.getResponse().getContentAsString()).get("id").asLong();

        // Bloqueia exclusão da categoria em uso (409)
        mockMvc.perform(delete("/api/categorias/" + catId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isConflict());

        // Busca textual e filtro por categoria funcionam para A
        mockMvc.perform(get("/api/documentos")
                        .param("q", "Archive")
                        .param("categoriaId", String.valueOf(catId))
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(docId));

        // Usuário B não enxerga nem acessa documento de A
        mockMvc.perform(get("/api/documentos")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        mockMvc.perform(get("/api/documentos/" + docId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Edição manual altera status para REVISADO
        String updateBody = """
                {
                  "titulo": "Arquitetura Archive v2",
                  "resumo": "Resumo revisado manualmente",
                  "categoriaId": %d,
                  "tags": ["java", "spring"]
                }
                """.formatted(catId);

        mockMvc.perform(put("/api/documentos/" + docId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAnalise").value("REVISADO"))
                .andExpect(jsonPath("$.tags", hasItem("java")));

        // Exclui documento e depois permite excluir a categoria
        mockMvc.perform(delete("/api/documentos/" + docId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/categorias/" + catId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
    }
}
