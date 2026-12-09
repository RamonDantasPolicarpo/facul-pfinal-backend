package dev.ramondp.p1_spring_security.service.extracao;

import dev.ramondp.p1_spring_security.exception.BadRequestException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtratorTextoHibridoTest {

    @Test
    void deveExtrairTextoDeArquivoTxtEPdfSelecionavel() throws Exception {
        OcrExecutor ocrNaoChamado = path -> {
            throw new AssertionError("OCR não deveria ser acionado");
        };
        ExtratorTextoHibrido extrator = new ExtratorTextoHibrido(ocrNaoChamado);

        MockMultipartFile txt = new MockMultipartFile(
                "arquivo", "nota.txt", "text/plain",
                "Conteúdo de teste UTF-8 com acentuação".getBytes(StandardCharsets.UTF_8));
        assertEquals("Conteúdo de teste UTF-8 com acentuação", extrator.extrair(txt));

        byte[] pdfBytes = criarPdfComTexto("Contrato de prestação de serviços do projeto Archive em 2026.");
        MockMultipartFile pdf = new MockMultipartFile("arquivo", "contrato.pdf", "application/pdf", pdfBytes);
        String textoExtraido = extrator.extrair(pdf);
        assertTrue(textoExtraido.contains("Contrato de prestação de serviços"));
    }

    @Test
    void deveAcionarOcrEmImagemEPdfSemTextoLimitadoA5Paginas() throws Exception {
        AtomicInteger chamadasOcr = new AtomicInteger(0);
        OcrExecutor ocrStub = path -> "Texto OCR página " + chamadasOcr.incrementAndGet();
        ExtratorTextoHibrido extrator = new ExtratorTextoHibrido(ocrStub);

        // Imagem PNG aciona OCR 1 vez
        MockMultipartFile img = new MockMultipartFile("arquivo", "recibo.png", "image/png", new byte[]{1, 2, 3});
        assertEquals("Texto OCR página 1", extrator.extrair(img));

        // PDF com 7 páginas sem texto deve limitar OCR às 5 primeiras páginas
        chamadasOcr.set(0);
        byte[] pdfEscaneado = criarPdfVazioComPaginas(7);
        MockMultipartFile pdf = new MockMultipartFile("arquivo", "scan.pdf", "application/pdf", pdfEscaneado);
        String resultado = extrator.extrair(pdf);

        assertEquals(5, chamadasOcr.get());
        assertTrue(resultado.contains("Texto OCR página 5"));
    }

    @Test
    void deveRejeitarFormatoNaoSuportado() {
        ExtratorTextoHibrido extrator = new ExtratorTextoHibrido(path -> "");
        MockMultipartFile exe = new MockMultipartFile("arquivo", "malware.exe", "application/octet-stream", new byte[]{1});

        assertThrows(BadRequestException.class, () -> extrator.extrair(exe));
    }

    private byte[] criarPdfComTexto(String texto) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(texto);
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] criarPdfVazioComPaginas(int paginas) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (int i = 0; i < paginas; i++) {
                doc.addPage(new PDPage());
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
