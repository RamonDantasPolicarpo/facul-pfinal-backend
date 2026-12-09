package dev.ramondp.p1_spring_security.dto.resquest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record DocumentoUpdateRequest(
        @NotBlank(message = "Título é obrigatório")
        @Size(max = 200, message = "Título deve ter no máximo 200 caracteres")
        String titulo,

        String resumo,

        @NotNull(message = "Categoria é obrigatória")
        Long categoriaId,

        List<String> tags
) {
}
