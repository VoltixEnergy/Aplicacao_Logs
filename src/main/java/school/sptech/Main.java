package school.sptech;

import com.fasterxml.jackson.databind.JsonNode;
import school.sptech.dto.AlertaRelatorioDTO;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {




    public static void main(String[] args) {
        Models models = new Models();

        S3Client s3Client = new S3Provider().getS3Client();
        String bucketName = "voltix-s3-bucket-gold";

        ScheduledExecutorService agendador = Executors.newSingleThreadScheduledExecutor();

        agendador.scheduleWithFixedDelay(() -> {
            try {
                executarMonitoramento(models, s3Client, bucketName);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 5, TimeUnit.MINUTES);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            agendador.shutdown();
            s3Client.close();
        }));
    }

    public static void executarMonitoramento(
            Models models,
            S3Client s3Client,
            String bucketName
    ) {
        GeradorHtml geradorHtml = new GeradorHtml();
        ConversorPdf conversorPdf = new ConversorPdf();
        DateTimeFormatter formatoArquivo = DateTimeFormatter.ofPattern("dd-MM-yyyy_HH-mm");

        List<String> empresasId = models.listAllIdEmpresa();

        for (String id : empresasId) {
            try {
                String key = "alerts/%s.json".formatted(id);
                String keyDestino = "alerts/processed/%s.json".formatted(id);

                JsonNode goldData = models.lerJsonS3(s3Client, bucketName, key);
                if (goldData == null) continue;

                JsonNode alertasData = goldData.get("alert_sender_data");
                if (alertasData == null || !alertasData.isArray()) continue;

                List<AlertaRelatorioDTO> alertasRelatorio = new ArrayList<>();

                for (int i = 0; i < alertasData.size(); i++) {
                    JsonNode alerta = alertasData.get(i);

                    String metricId = alerta.get("metric_id").asText(); // UUID como String
                    int alertType = alerta.get("alert_type").asInt();
                    String title = alerta.get("title").asText();
                    String description = alerta.get("description").asText();

                    String macAddress = models.selectMacAddressFromMetricId(metricId);

                    models.sendAlertToJira(macAddress, title);
                    System.out.println("PASSOU JIRA");
                    models.insertAlerta(metricId, alertType, description);
                    System.out.println("PASSOU INSERT");

                    alertasRelatorio.add(new AlertaRelatorioDTO(
                            metricId,
                            macAddress,
                            title,
                            description
                    ));
                    System.out.println("ADD RELATORIO");

                }

                if (!alertasRelatorio.isEmpty()) {
                    String html = geradorHtml.gerarHtmlRelatorioAlertas(id, alertasRelatorio);
                    byte[] pdfBytes = conversorPdf.converterHtmlParaBytesPdf(html);

                    String dataHora = LocalDateTime.now().format(formatoArquivo);
                    String keyPdf = "relatorios/relatorio-alertas_%s.pdf".formatted(id);

                    models.enviarPdfS3(s3Client, bucketName, keyPdf, pdfBytes);
                }

                models.moverArquivoS3(
                        s3Client,
                        bucketName,
                        key,
                        bucketName,
                        keyDestino
                );

            } catch (Exception e) {
                System.err.println("Erro ao processar empresa " + id + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}