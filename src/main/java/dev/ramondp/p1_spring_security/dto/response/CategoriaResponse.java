package dev.ramondp.p1_spring_security.dto.response;

import dev.ramondp.p1_spring_security.model.Categoria;

public record CategoriaResponse(
        Long id,
        String nome,
        boolean padrao
) {
    public static CategoriaResponse from(Categoria categoria) {
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNome(),
                categoria.isPadrao()
        );
    }
}
