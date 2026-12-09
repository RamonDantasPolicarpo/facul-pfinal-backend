package dev.ramondp.p1_spring_security.service.extracao;

import org.springframework.web.multipart.MultipartFile;

public interface ExtratorTextoDocumento {

    String extrair(MultipartFile arquivo);
}
