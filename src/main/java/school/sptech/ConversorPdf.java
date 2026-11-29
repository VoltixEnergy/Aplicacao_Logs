package school.sptech;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class ConversorPdf {

    public byte[] converterHtmlParaBytesPdf(String html) {
        System.out.println("Iniciando conversão do HTML para PDF em memória...");

        try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(html, null);
            builder.toStream(saida);
            builder.run();

            System.out.println("PDF gerado em memória com sucesso!");
            return saida.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erro ao gerar o PDF: " + e.getMessage(), e);
        }
    }
}