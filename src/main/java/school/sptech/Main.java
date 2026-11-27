package school.sptech;

import com.fasterxml.jackson.databind.JsonNode;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class Main {

    public static void main(String[] args) {

        Models models = new Models();

        // ------------------------------------------ S3 ---------------------------------------------------

        // Nessa parte o codigo vai pegar os dados dos buckes
        // aqui vai ser expecificamente o gold pela regra de negocio
        S3Client s3Client = new S3Provider().getS3Client();
        String bucketName = "s3-bucket-s3-activity"; // ex: bucket-raw-bronze-01



        // ------------------------------------------ AGENDAMENTO ------------------------------------------

        ScheduledExecutorService agendador = Executors.newSingleThreadScheduledExecutor();

        agendador.scheduleWithFixedDelay(() -> {
            try {
                executarMonitoramento(models, s3Client, bucketName);

            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }, 0, 5, TimeUnit.MINUTES);


        // Quando o programa for encerrado, para o agendamento e fecha a conexã com o S3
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



        List<String> empresasId = models.listAllIdEmpresa();

        for (String id : empresasId) {
            try {
                String key = "gold/%s.json".formatted(id); // ex: 01-bronze/2026-04-06_10-30_ap01.json
                String keyDesino = "gold/nao-existe/%s.json".formatted(id); // seguindo o exemplo de cima -> ex: 01-bronze/processed/2026-04-06_10-30_ap01.json

                //------------------------------------------------ MAIN -------------------------------------------------------------------

                try {
                    // nesse momento vai procurar o bucket e como o nosso arquivo é json tive que importar outra biblioteca para salvar o json que estava no bucket
                    // como uma variavel normal no java

                    JsonNode goldData = models.lerJsonS3(s3Client,bucketName,key);

                    // Aqui após lido o arquivo, separo a parte do json que o java vai usar,
                    // em poucas palavras descartamos o resto json que é desnecessario
                    goldData = goldData.get("alert_sender_data");

                    // nesse momento a variavel ja é basicamente um vetor, só que melhor,
                    // então eu levei em consideração que o json ele apenas vai se reescrever por cima,
                    // assim ele passa por todas as anomalias que a ETL já separou
                    for (int i = 0; i < goldData.size(); i++) {
                        // nesse momento ele vai pegar o macaddress porque eu penso que é a melhor maneira de pegar os dados
                        // do cliente e enviar para o JIRA de um modo mais seguro
                        String macAddress = models.selectMacAddressFromMetricId(goldData.get(i).get("metric_id").asText());
                        try {
                            // aqui ele ja vai mandar os dados tanto para o JIRA
                            models.sendAlertToJira(macAddress, goldData.get(i).get("title").asText());
                            // tanto salvar no MYSQL que enviou o alerta
                            models.insertAlerta(
                                    goldData.get(i).get("metric_id").asInt(), // ASTEXT()???
                                    goldData.get(i).get("priority").asInt(),
                                    goldData.get(i).get("title").asText(),
                                    goldData.get(i).get("description").asText()
                            );

                        } catch (RuntimeException e) {
                            throw new RuntimeException(e);
                        }
                    }

                    // aqui nós vamos mover o arquivo para a pasta de processados
                    models.moverArquivoS3(
                            s3Client,
                            bucketName,
                            key,
                            bucketName,
                            keyDesino
                    );

                } catch (Exception e) {
                    // vai pegar qualquer excessao que ocorra, e aqui encerra o código
                    throw new RuntimeException(e);
                }
            } catch (RuntimeException e) {
                System.out.println(e.getMessage());
            }
        }
    }
}