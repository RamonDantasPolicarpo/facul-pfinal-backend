package dev.ramondp.p1_spring_security.service.ia;

import java.util.List;

public interface AnalisadorDocumentoIA {

    ResultadoAnaliseIA analisar(
            String conteudoExtraido,
            String orientacaoUsuario,
            List<String> categoriasDisponiveis
    );
}
