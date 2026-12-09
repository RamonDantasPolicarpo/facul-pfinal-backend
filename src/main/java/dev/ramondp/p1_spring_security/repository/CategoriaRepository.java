package dev.ramondp.p1_spring_security.repository;

import dev.ramondp.p1_spring_security.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    List<Categoria> findAllByPadraoTrueOrUsuarioIdOrderByPadraoDescNomeAsc(Long usuarioId);

    Optional<Categoria> findByPadraoTrueAndNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndPadraoTrue(String nome);

    boolean existsByNomeIgnoreCaseAndUsuarioId(String nome, Long usuarioId);

    boolean existsByNomeIgnoreCaseAndUsuarioIdAndIdNot(String nome, Long usuarioId, Long id);
}
