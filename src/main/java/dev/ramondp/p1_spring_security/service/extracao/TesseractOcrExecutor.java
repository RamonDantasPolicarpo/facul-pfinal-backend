package dev.ramondp.p1_spring_security.service.extracao;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

@Component
public class TesseractOcrExecutor implements OcrExecutor {

    private static final long TIMEOUT_SEGUNDOS = 30;

    @Override
    public String extrairTexto(Path imagemPath) {
        ProcessBuilder pb = new ProcessBuilder(
                "tesseract",
                imagemPath.toAbsolutePath().toString(),
                "stdout",
                "-l",
                "por+eng"
        );
        // stderr carries Tesseract diagnostics ("Estimating resolution as ..."), never OCR text:
        // merging it into stdout leaked those lines into the Documento's conteudoExtraido.
        pb.redirectError(ProcessBuilder.Redirect.DISCARD);

        try {
            Process process = pb.start();
            byte[] output = process.getInputStream().readAllBytes();
            boolean finished = process.waitFor(TIMEOUT_SEGUNDOS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException("Tesseract OCR excedeu o tempo limite");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("Falha ao executar Tesseract OCR (exit=" + process.exitValue() + ")");
            }
            return new String(output, StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            throw new IllegalStateException("Tesseract OCR não está disponível no ambiente", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Execução do Tesseract OCR interrompida", e);
        }
    }
}
