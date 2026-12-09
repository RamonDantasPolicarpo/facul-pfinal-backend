package dev.ramondp.p1_spring_security.controller;

import dev.ramondp.p1_spring_security.dto.response.DocumentoResponse;
import dev.ramondp.p1_spring_security.dto.resquest.DocumentoUpdateRequest;
import dev.ramondp.p1_spring_security.model.StatusAnalise;
import dev.ramondp.p1_spring_security.service.DocumentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documentos")
@Tag(name = "Documentos", description = "Catalogação, busca, edição e exclusão de documentos")
public class DocumentoController {

    private final DocumentoService documentoService;

    public DocumentoController(DocumentoService documentoService) {
        this.documentoService = documentoService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Criar documento a partir de texto e/ou arquivo")
    public ResponseEntity<DocumentoResponse> criar(
            Authentication authentication,
            @RequestPart(value = "arquivo", required = false) MultipartFile arquivo,
            @RequestParam(value = "texto", required = false) String texto,
            @RequestParam(value = "titulo", required = false) String titulo,
            @RequestParam(value = "categoriaId", required = false) Long categoriaId) {
        Long usuarioId = (Long) authentication.getPrincipal();
        DocumentoResponse response = documentoService.criar(usuarioId, arquivo, texto, titulo, categoriaId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Listar documentos do usuário com paginação e filtros")
    public ResponseEntity<Page<DocumentoResponse>> listar(
            Authentication authentication,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) StatusAnalise statusAnalise,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long usuarioId = (Long) authentication.getPrincipal();
        Pageable pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "criadoEm"));
        return ResponseEntity.ok(documentoService.listar(usuarioId, categoriaId, statusAnalise, q, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalhes de um documento do usuário")
    public ResponseEntity<DocumentoResponse> buscarPorId(
            Authentication authentication,
            @PathVariable Long id) {
        Long usuarioId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(documentoService.buscarPorId(usuarioId, id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar metadados do documento (marca status como REVISADO)")
    public ResponseEntity<DocumentoResponse> atualizar(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody DocumentoUpdateRequest request) {
        Long usuarioId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(documentoService.atualizar(usuarioId, id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir um documento do usuário")
    public ResponseEntity<Void> excluir(
            Authentication authentication,
            @PathVariable Long id) {
        Long usuarioId = (Long) authentication.getPrincipal();
        documentoService.excluir(usuarioId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/analisar")
    @Operation(summary = "Reanalisar documento existente utilizando a IA local")
    public ResponseEntity<DocumentoResponse> reanalisar(
            Authentication authentication,
            @PathVariable Long id) {
        Long usuarioId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(documentoService.reanalisar(usuarioId, id));
    }

    @PostMapping("/{id}/aceitar-sugestao")
    @Operation(summary = "Criar/vincular a categoria sugerida pela IA ao documento")
    public ResponseEntity<DocumentoResponse> aceitarSugestao(
            Authentication authentication,
            @PathVariable Long id) {
        Long usuarioId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(documentoService.aceitarSugestao(usuarioId, id));
    }
}
