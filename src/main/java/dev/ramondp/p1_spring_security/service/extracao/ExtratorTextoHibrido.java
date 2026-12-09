package dev.ramondp.p1_spring_security.service.extracao;

import dev.ramondp.p1_spring_security.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

@Service
public class ExtratorTextoHibrido implements ExtratorTextoDocumento {

    private static final int MAX_PAGINAS_OCR = 5;
    private static final float OCR_DPI = 150f;
    private static final int MIN_TEXTO_SELECIONAVEL = 30;

    private final OcrExecutor ocrExecutor;

    public ExtratorTextoHibrido(OcrExecutor ocrExecutor) {
        this.ocrExecutor = ocrExecutor;
    }

    @Override
    public String extrair(MultipartFile arquivo) {
        String extensao = obterExtensao(arquivo.getOriginalFilename(), arquivo.getContentType());

        try {
            String textoExtraido = switch (extensao) {
                case "txt" -> new String(arquivo.getBytes(), StandardCharsets.UTF_8).trim();
                case "pdf" -> extrairDePdf(arquivo.getBytes());
                case "png", "jpg", "jpeg" -> extrairDeImagem(arquivo.getBytes(), extensao);
                default -> throw new BadRequestException("Formato de arquivo não suportado. Envie .txt, .pdf, .png ou .jpg");
            };

            if (textoExtraido == null || textoExtraido.isBlank()) {
                throw new BadRequestException("Não foi possível extrair conteúdo textual do arquivo enviado");
            }
            return textoExtraido;
        } catch (BadRequestException e) {
            throw e;
        } catch (IOException e) {
            throw new BadRequestException("Erro ao ler o arquivo enviado");
        }
    }

    private String extrairDePdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String textoPdf = stripper.getText(document);
            if (textoPdf != null && textoPdf.trim().length() >= MIN_TEXTO_SELECIONAVEL) {
                return textoPdf.trim();
            }

            // Fallback automático para OCR em PDFs escaneados/comprimidos (limitado às 5 primeiras páginas)
            PDFRenderer renderer = new PDFRenderer(document);
            int totalPaginas = Math.min(document.getNumberOfPages(), MAX_PAGINAS_OCR);
            StringBuilder ocrAcumulado = new StringBuilder();

            for (int page = 0; page < totalPaginas; page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, OCR_DPI, ImageType.RGB);
                Path tempFile = Files.createTempFile("archive-ocr-page-", ".png");
                try {
                    ImageIO.write(image, "png", tempFile.toFile());
                    String textoPagina = ocrExecutor.extrairTexto(tempFile);
                    if (textoPagina != null && !textoPagina.isBlank()) {
                        if (!ocrAcumulado.isEmpty()) {
                            ocrAcumulado.append("\n");
                        }
                        ocrAcumulado.append(textoPagina);
                    }
                } finally {
                    Files.deleteIfExists(tempFile);
                }
            }
            return ocrAcumulado.toString().trim();
        }
    }

    private String extrairDeImagem(byte[] bytes, String extensao) throws IOException {
        Path tempFile = Files.createTempFile("archive-ocr-img-", "." + extensao);
        try {
            Files.write(tempFile, bytes);
            return ocrExecutor.extrairTexto(tempFile);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private String obterExtensao(String nomeOriginal, String contentType) {
        if (nomeOriginal != null && nomeOriginal.contains(".")) {
            return nomeOriginal.substring(nomeOriginal.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        if ("text/plain".equalsIgnoreCase(contentType)) {
            return "txt";
        }
        if ("application/pdf".equalsIgnoreCase(contentType)) {
            return "pdf";
        }
        if ("image/png".equalsIgnoreCase(contentType)) {
            return "png";
        }
        if ("image/jpeg".equalsIgnoreCase(contentType) || "image/jpg".equalsIgnoreCase(contentType)) {
            return "jpg";
        }
        return "";
    }
}
