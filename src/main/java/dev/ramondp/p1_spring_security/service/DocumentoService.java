package dev.ramondp.p1_spring_security.service;

import dev.ramondp.p1_spring_security.dto.response.DocumentoResponse;
import dev.ramondp.p1_spring_security.dto.resquest.DocumentoUpdateRequest;
import dev.ramondp.p1_spring_security.exception.BadRequestException;
import dev.ramondp.p1_spring_security.exception.ResourceNotFoundException;
import dev.ramondp.p1_spring_security.model.Categoria;
import dev.ramondp.p1_spring_security.model.Documento;
import dev.ramondp.p1_spring_security.model.StatusAnalise;
import dev.ramondp.p1_spring_security.model.User;
import dev.ramondp.p1_spring_security.repository.CategoriaRepository;
import dev.ramondp.p1_spring_security.repository.DocumentoRepository;
import dev.ramondp.p1_spring_security.repository.UserRepository;
import dev.ramondp.p1_spring_security.service.extracao.ExtratorTextoDocumento;
import dev.ramondp.p1_spring_security.service.ia.AnalisadorDocumentoIA;
import dev.ramondp.p1_spring_security.service.ia.ResultadoAnaliseIA;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DocumentoService {

    private static final Logger log = LoggerFactory.getLogger(DocumentoService.class);

    private final DocumentoRepository documentoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UserRepository userRepository;
    private final ExtratorTextoDocumento extratorTextoDocumento;
    private final AnalisadorDocumentoIA analisadorDocumentoIA;

    public DocumentoService(
            DocumentoRepository documentoRepository,
            CategoriaRepository categoriaRepository,
            UserRepository userRepository,
            ExtratorTextoDocumento extratorTextoDocumento,
            AnalisadorDocumentoIA analisadorDocumentoIA) {
        this.documentoRepository = documentoRepository;
        this.categoriaRepository = categoriaRepository;
        this.userRepository = userRepository;
        this.extratorTextoDocumento = extratorTextoDocumento;
        this.analisadorDocumentoIA = analisadorDocumentoIA;
    }

    @Transactional
    public DocumentoResponse criar(
            Long usuarioId,
            MultipartFile arquivo,
            String texto,
            String titulo,
            Long categoriaId) {
        boolean temArquivo = arquivo != null && !arquivo.isEmpty();
        boolean temTexto = texto != null && !texto.isBlank();

        if (!temArquivo && !temTexto) {
            throw new BadRequestException("Informe um texto ou envie um arquivo");
        }

        User usuario = userRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        boolean categoriaManualInformada = categoriaId != null;
        Categoria categoria = resolverCategoria(usuarioId, categoriaId);
        String conteudoLimpo;
        String tipoEntrada;
        String nomeArquivoOriginal = null;
        String orientacao = null;

        if (temArquivo) {
            conteudoLimpo = extratorTextoDocumento.extrair(arquivo);
            nomeArquivoOriginal = arquivo.getOriginalFilename();
            if (temTexto) {
                orientacao = texto.trim();
                tipoEntrada = "ARQUIVO_COM_ORIENTACAO";
            } else {
                tipoEntrada = "ARQUIVO";
            }
        } else {
            conteudoLimpo = texto.trim();
            tipoEntrada = "TEXTO";
        }

        Documento doc = new Documento();
        doc.setUsuario(usuario);
        doc.setCategoria(categoria);
        doc.setTitulo(resolverTitulo(titulo, nomeArquivoOriginal, conteudoLimpo));
        doc.setNomeArquivoOriginal(nomeArquivoOriginal);
        doc.setTipoEntrada(tipoEntrada);
        doc.setConteudoExtraido(conteudoLimpo);

        aplicarAnaliseIA(doc, usuarioId, orientacao, categoriaManualInformada);

        return DocumentoResponse.from(documentoRepository.save(doc));
    }

    @Transactional
    public DocumentoResponse reanalisar(Long usuarioId, Long id) {
        Documento doc = buscarEntidadeDoUsuario(usuarioId, id);
        aplicarAnaliseIA(doc, usuarioId, null, false);
        return DocumentoResponse.from(documentoRepository.save(doc));
    }

    @Transactional
    public DocumentoResponse aceitarSugestao(Long usuarioId, Long id) {
        Documento doc = buscarEntidadeDoUsuario(usuarioId, id);
        String sugerida = doc.getCategoriaSugerida();
        if (sugerida == null || sugerida.isBlank()) {
            throw new BadRequestException("Este documento não possui categoria sugerida");
        }

        String nomeSugerido = sugerida.trim();
        if (nomeSugerido.length() > 100) {
            nomeSugerido = nomeSugerido.substring(0, 100);
        }

        final String nomeFinal = nomeSugerido;
        List<Categoria> disponiveis = categoriaRepository
                .findAllByPadraoTrueOrUsuarioIdOrderByPadraoDescNomeAsc(usuarioId);

        Categoria categoria = disponiveis.stream()
                .filter(c -> c.getNome().equalsIgnoreCase(nomeFinal))
                .findFirst()
                .orElseGet(() -> {
                    Categoria nova = new Categoria();
                    nova.setNome(nomeFinal);
                    nova.setPadrao(false);
                    nova.setUsuario(doc.getUsuario());
                    return categoriaRepository.save(nova);
                });

        doc.setCategoria(categoria);
        doc.setCategoriaSugerida(null);
        doc.setStatusAnalise(StatusAnalise.REVISADO);

        return DocumentoResponse.from(documentoRepository.save(doc));
    }

    @Transactional(readOnly = true)
    public Page<DocumentoResponse> listar(
            Long usuarioId,
            Long categoriaId,
            StatusAnalise statusAnalise,
            String q,
            Pageable pageable) {
        Specification<Documento> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("usuario").get("id"), usuarioId));

            if (categoriaId != null) {
                predicates.add(cb.equal(root.get("categoria").get("id"), categoriaId));
            }
            if (statusAnalise != null) {
                predicates.add(cb.equal(root.get("statusAnalise"), statusAnalise));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("titulo")), pattern),
                        cb.like(cb.lower(root.get("conteudoExtraido")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("resumo"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("tags"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return documentoRepository.findAll(spec, pageable).map(DocumentoResponse::from);
    }

    @Transactional(readOnly = true)
    public DocumentoResponse buscarPorId(Long usuarioId, Long id) {
        return DocumentoResponse.from(buscarEntidadeDoUsuario(usuarioId, id));
    }

    @Transactional
    public DocumentoResponse atualizar(Long usuarioId, Long id, DocumentoUpdateRequest request) {
        Documento doc = buscarEntidadeDoUsuario(usuarioId, id);
        Categoria categoria = resolverCategoria(usuarioId, request.categoriaId());

        doc.setTitulo(request.titulo().trim());
        doc.setResumo(request.resumo() != null ? request.resumo().trim() : null);
        doc.setCategoria(categoria);
        doc.setTags(normalizarTags(request.tags()));
        doc.setStatusAnalise(StatusAnalise.REVISADO);

        return DocumentoResponse.from(documentoRepository.save(doc));
    }

    @Transactional
    public void excluir(Long usuarioId, Long id) {
        Documento doc = buscarEntidadeDoUsuario(usuarioId, id);
        documentoRepository.delete(doc);
    }

    private void aplicarAnaliseIA(
            Documento doc,
            Long usuarioId,
            String orientacao,
            boolean manterCategoriaManual) {
        List<Categoria> disponiveis = categoriaRepository
                .findAllByPadraoTrueOrUsuarioIdOrderByPadraoDescNomeAsc(usuarioId);
        List<String> nomesDisponiveis = disponiveis.stream().map(Categoria::getNome).toList();

        try {
            ResultadoAnaliseIA resultado = analisadorDocumentoIA.analisar(
                    doc.getConteudoExtraido(), orientacao, nomesDisponiveis);

            String resumoIA = (resultado.resumo() != null && !resultado.resumo().isBlank())
                    ? resultado.resumo().trim()
                    : gerarResumoProvisorio(doc.getConteudoExtraido());
            doc.setResumo(resumoIA);
            doc.setTags(normalizarTags(resultado.tags()));

            if (!manterCategoriaManual) {
                Categoria categoriaEscolhida = disponiveis.stream()
                        .filter(c -> resultado.categoriaEscolhida() != null
                                && c.getNome().equalsIgnoreCase(resultado.categoriaEscolhida().trim()))
                        .findFirst()
                        .orElseGet(() -> buscarCategoriaOutros(disponiveis));

                doc.setCategoria(categoriaEscolhida);

                String sugerida = resultado.categoriaSugerida();
                boolean sugeriuNova = sugerida != null && !sugerida.isBlank()
                        && disponiveis.stream().noneMatch(c -> c.getNome().equalsIgnoreCase(sugerida.trim()))
                        && "Outros".equalsIgnoreCase(categoriaEscolhida.getNome());
                doc.setCategoriaSugerida(sugeriuNova ? sugerida.trim() : null);
            } else {
                doc.setCategoriaSugerida(null);
            }

            doc.setStatusAnalise(StatusAnalise.ANALISADO);
        } catch (Exception ex) {
            log.warn("Falha ao analisar documento com IA local, aplicando fallback PENDENTE_IA: {}", ex.getMessage());
            if (!manterCategoriaManual) {
                doc.setCategoria(buscarCategoriaOutros(disponiveis));
            }
            doc.setResumo(gerarResumoProvisorio(doc.getConteudoExtraido()));
            doc.setCategoriaSugerida(null);
            doc.setStatusAnalise(StatusAnalise.PENDENTE_IA);
        }
    }

    private Categoria buscarCategoriaOutros(List<Categoria> disponiveis) {
        return disponiveis.stream()
                .filter(c -> "Outros".equalsIgnoreCase(c.getNome()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Categoria padrão 'Outros' não encontrada"));
    }

    private Documento buscarEntidadeDoUsuario(Long usuarioId, Long id) {
        return documentoRepository.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento não encontrado"));
    }

    private Categoria resolverCategoria(Long usuarioId, Long categoriaId) {
        if (categoriaId == null) {
            return categoriaRepository.findByPadraoTrueAndNomeIgnoreCase("Outros")
                    .orElseThrow(() -> new ResourceNotFoundException("Categoria padrão 'Outros' não encontrada"));
        }

        Categoria categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));

        if (!categoria.isPadrao()
                && (categoria.getUsuario() == null || !Long.valueOf(categoria.getUsuario().getId()).equals(usuarioId))) {
            throw new ResourceNotFoundException("Categoria não encontrada");
        }
        return categoria;
    }

    private String resolverTitulo(String titulo, String nomeArquivo, String conteudo) {
        if (titulo != null && !titulo.isBlank()) {
            String limpo = titulo.trim();
            return limpo.length() > 200 ? limpo.substring(0, 200) : limpo;
        }
        if (nomeArquivo != null && !nomeArquivo.isBlank()) {
            return nomeArquivo.length() > 200 ? nomeArquivo.substring(0, 200) : nomeArquivo;
        }
        String primeiraLinha = conteudo.lines().findFirst().orElse("Documento sem título").trim();
        if (primeiraLinha.isBlank()) {
            return "Documento sem título";
        }
        return primeiraLinha.length() > 80 ? primeiraLinha.substring(0, 80) + "..." : primeiraLinha;
    }

    private String gerarResumoProvisorio(String conteudo) {
        if (conteudo.length() <= 200) {
            return conteudo;
        }
        return conteudo.substring(0, 200) + "...";
    }

    private String normalizarTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        String joined = tags.stream()
                .filter(t -> t != null && !t.isBlank())
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining(", "));
        if (joined.isBlank()) {
            return null;
        }
        return joined.length() > 500 ? joined.substring(0, 500) : joined;
    }
}
