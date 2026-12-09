package dev.ramondp.p1_spring_security.service.extracao;

import java.nio.file.Path;

public interface OcrExecutor {

    String extrairTexto(Path imagemPath);
}
