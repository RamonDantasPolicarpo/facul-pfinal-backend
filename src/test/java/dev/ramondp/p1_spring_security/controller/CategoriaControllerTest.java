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
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registrarELogar(String emailPrefix) throws Exception {
        String email = emailPrefix + "-" + UUID.randomUUID() + "@archive.dev";
        String registerBody = """
                {
                  "name": "Usuário Teste",
                  "email": "%s",
                  "password": "123"
                }
                """.formatted(email);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated());

        String loginBody = """
                {
                  "email": "%s",
                  "password": "123"
                }
                """.formatted(email);

        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void deveListarCategoriasPadraoEGerenciarPersonalizadasComIsolamento() throws Exception {
        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isUnauthorized());

        String tokenA = registrarELogar("usera");
        String tokenB = registrarELogar("userb");

        // Usuário A vê as 6 categorias padrão globais
        MvcResult listResult = mockMvc.perform(get("/api/categorias")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[*].nome", hasItem("Outros")))
                .andReturn();

        JsonNode padroes = objectMapper.readTree(listResult.getResponse().getContentAsString());
        long padraoId = padroes.get(0).get("id").asLong();

        // Bloqueia edição e exclusão de categoria padrão global (403)
        mockMvc.perform(put("/api/categorias/" + padraoId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Alterada\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/categorias/" + padraoId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        // Usuário A cria categoria personalizada
        MvcResult createResult = mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Viagens\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Viagens"))
                .andExpect(jsonPath("$.padrao").value(false))
                .andReturn();

        long customId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Duplicidade com categoria padrão ou própria retorna 409
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"financeiro\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"viagens\"}"))
                .andExpect(status().isConflict());

        // Usuário B não enxerga nem consegue editar/excluir categoria de A
        mockMvc.perform(get("/api/categorias")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", not(hasItem("Viagens"))));

        mockMvc.perform(put("/api/categorias/" + customId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Hack\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/categorias/" + customId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Usuário A edita e exclui sua própria categoria
        mockMvc.perform(put("/api/categorias/" + customId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Viagens Corporativas\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Viagens Corporativas"));

        mockMvc.perform(delete("/api/categorias/" + customId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());
    }
}
