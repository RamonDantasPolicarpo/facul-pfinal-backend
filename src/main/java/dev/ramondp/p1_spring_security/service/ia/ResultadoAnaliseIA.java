package dev.ramondp.p1_spring_security.service.ia;

import java.util.List;

public record ResultadoAnaliseIA(
        String resumo,
        String categoriaEscolhida,
        String categoriaSugerida,
        List<String> tags
) {
}
