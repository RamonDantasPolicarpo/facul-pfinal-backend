# Extração híbrida de texto com Apache PDFBox e fallback automático para Tesseract OCR

Para suportar texto colado, `.txt`, `.pdf` (com texto selecionável ou escaneado como imagem) e imagens (`.png`/`.jpg`), a extração usa Apache PDFBox primeiro e aciona o Tesseract OCR automaticamente quando a entrada é imagem ou quando o PDF retorna texto vazio/insuficiente.

## Considered Options

- **Apenas texto e PDF selecionável (sem OCR)**: descartado porque PDFs escaneados/comprimidos e fotos de documentos ficariam sem conteúdo extraído.
- **OCR via LLM multimodal (Vision)**: descartado pelo alto consumo de RAM e lentidão em CPUs comuns; o Tesseract OCR roda 100% em CPU com ~50–100 MB de RAM.

## Consequences

- O `Dockerfile` da API precisará instalar `tesseract-ocr` e `tesseract-ocr-por`, além de limitar o número de páginas renderizadas de PDFs escaneados (ex: até 3–5 páginas) para evitar lentidão em uploads grandes.
