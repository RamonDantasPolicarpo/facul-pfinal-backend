package dev.ramondp.p1_spring_security.controller;

import dev.ramondp.p1_spring_security.dto.response.CategoriaResponse;
import dev.ramondp.p1_spring_security.dto.resquest.CategoriaRequest;
import dev.ramondp.p1_spring_security.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
@Tag(name = "Categorias", description = "Listagem de categorias padrão e gestão de categorias personalizadas")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    @Operation(summary = "Listar categorias disponíveis (padrão globais + personalizadas do usuário)")
    public ResponseEntity<List<CategoriaResponse>> listar(Authentication authentication) {
        Long usuarioId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(categoriaService.listarPorUsuario(usuarioId));
    }

    @PostMapping
    @Operation(summary = "Criar uma categoria personalizada")
    public ResponseEntity<CategoriaResponse> criar(
            Authentication authentication,
            @Valid @RequestBody CategoriaRequest request) {
        Long usuarioId = (Long) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(categoriaService.criar(usuarioId, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar o nome de uma categoria personalizada")
    public ResponseEntity<CategoriaResponse> atualizar(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody CategoriaRequest request) {
        Long usuarioId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(categoriaService.atualizar(usuarioId, id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir uma categoria personalizada sem documentos vinculados")
    public ResponseEntity<Void> excluir(
            Authentication authentication,
            @PathVariable Long id) {
        Long usuarioId = (Long) authentication.getPrincipal();
        categoriaService.excluir(usuarioId, id);
        return ResponseEntity.noContent().build();
    }
}
