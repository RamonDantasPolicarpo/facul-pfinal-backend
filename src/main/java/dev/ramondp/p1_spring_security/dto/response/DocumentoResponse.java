package dev.ramondp.p1_spring_security.dto.response;

import dev.ramondp.p1_spring_security.model.Documento;
import dev.ramondp.p1_spring_security.model.StatusAnalise;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public record DocumentoResponse(
        Long id,
        String titulo,
        String nomeArquivoOriginal,
        String tipoEntrada,
        String conteudoExtraido,
        String resumo,
        Long categoriaId,
        String categoriaNome,
        String categoriaSugerida,
        List<String> tags,
        StatusAnalise statusAnalise,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static DocumentoResponse from(Documento doc) {
        List<String> tagList = (doc.getTags() == null || doc.getTags().isBlank())
                ? List.of()
                : Arrays.stream(doc.getTags().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .toList();

        return new DocumentoResponse(
                doc.getId(),
                doc.getTitulo(),
                doc.getNomeArquivoOriginal(),
                doc.getTipoEntrada(),
                doc.getConteudoExtraido(),
                doc.getResumo(),
                doc.getCategoria().getId(),
                doc.getCategoria().getNome(),
                doc.getCategoriaSugerida(),
                tagList,
                doc.getStatusAnalise(),
                doc.getCriadoEm(),
                doc.getAtualizadoEm()
        );
    }
}
