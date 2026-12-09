package dev.ramondp.p1_spring_security.service;

import dev.ramondp.p1_spring_security.dto.response.CategoriaResponse;
import dev.ramondp.p1_spring_security.dto.resquest.CategoriaRequest;
import dev.ramondp.p1_spring_security.exception.BusinessConflictException;
import dev.ramondp.p1_spring_security.exception.ForbiddenOperationException;
import dev.ramondp.p1_spring_security.exception.ResourceNotFoundException;
import dev.ramondp.p1_spring_security.model.Categoria;
import dev.ramondp.p1_spring_security.model.User;
import dev.ramondp.p1_spring_security.repository.CategoriaRepository;
import dev.ramondp.p1_spring_security.repository.DocumentoRepository;
import dev.ramondp.p1_spring_security.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final DocumentoRepository documentoRepository;
    private final UserRepository userRepository;

    public CategoriaService(
            CategoriaRepository categoriaRepository,
            DocumentoRepository documentoRepository,
            UserRepository userRepository) {
        this.categoriaRepository = categoriaRepository;
        this.documentoRepository = documentoRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarPorUsuario(Long usuarioId) {
        return categoriaRepository.findAllByPadraoTrueOrUsuarioIdOrderByPadraoDescNomeAsc(usuarioId)
                .stream()
                .map(CategoriaResponse::from)
                .toList();
    }

    @Transactional
    public CategoriaResponse criar(Long usuarioId, CategoriaRequest request) {
        String nomeLimpo = request.nome().trim();
        validarNomeUnico(nomeLimpo, usuarioId, null);

        User usuario = userRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        Categoria categoria = new Categoria();
        categoria.setNome(nomeLimpo);
        categoria.setPadrao(false);
        categoria.setUsuario(usuario);

        return CategoriaResponse.from(categoriaRepository.save(categoria));
    }

    @Transactional
    public CategoriaResponse atualizar(Long usuarioId, Long categoriaId, CategoriaRequest request) {
        Categoria categoria = buscarCategoriaEditavel(usuarioId, categoriaId, "alteradas");
        String nomeLimpo = request.nome().trim();
        validarNomeUnico(nomeLimpo, usuarioId, categoriaId);

        categoria.setNome(nomeLimpo);
        return CategoriaResponse.from(categoriaRepository.save(categoria));
    }

    @Transactional
    public void excluir(Long usuarioId, Long categoriaId) {
        Categoria categoria = buscarCategoriaEditavel(usuarioId, categoriaId, "excluídas");
        if (documentoRepository.existsByCategoriaId(categoriaId)) {
            throw new BusinessConflictException("Não é possível excluir uma categoria que possui documentos vinculados");
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria buscarCategoriaEditavel(Long usuarioId, Long categoriaId, String acao) {
        Categoria categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));

        if (categoria.isPadrao()) {
            throw new ForbiddenOperationException("Categorias padrão do sistema não podem ser " + acao);
        }

        if (categoria.getUsuario() == null || !Long.valueOf(categoria.getUsuario().getId()).equals(usuarioId)) {
            throw new ResourceNotFoundException("Categoria não encontrada");
        }

        return categoria;
    }

    private void validarNomeUnico(String nome, Long usuarioId, Long ignoreId) {
        if (categoriaRepository.existsByNomeIgnoreCaseAndPadraoTrue(nome)) {
            throw new BusinessConflictException("Já existe uma categoria padrão com esse nome");
        }
        boolean duplicadaNoUsuario = ignoreId == null
                ? categoriaRepository.existsByNomeIgnoreCaseAndUsuarioId(nome, usuarioId)
                : categoriaRepository.existsByNomeIgnoreCaseAndUsuarioIdAndIdNot(nome, usuarioId, ignoreId);
        if (duplicadaNoUsuario) {
            throw new BusinessConflictException("Você já possui uma categoria com esse nome");
        }
    }
}
