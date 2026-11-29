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
        String bucketName = "voltix-s3-bucket-gold"; // ex: bucket-raw-bronze-01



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
                String key = "alerts/%s.json".formatted(id); // ex: 01-bronze/2026-04-06_10-30_ap01.json
                String keyDesino = "alerts/processed/%s.json".formatted(id); // seguindo o exemplo de cima -> ex: 01-bronze/processed/2026-04-06_10-30_ap01.json

                //------------------------------------------------ MAIN -------------------------------------------------------------------

                try {
                    // nesse momento vai procurar o bucket e como o nosso arquivo é json tive que importar outra biblioteca para salvar o json que estava no bucket
                    // como uma variavel normal no java

                    JsonNode goldData = models.lerJsonS3(s3Client,bucketName,key);

                    // Aqui após lido o arquivo, separo a parte do json que o java vai usar,
                    // em poucas palavras descartamos o resto json que é desnecessario
                    System.out.println(goldData);
                    JsonNode alertasData = goldData.get("alert_sender_data");

                    // nesse momento a variavel ja é basicamente um vetor, só que melhor,
                    // então eu levei em consideração que o json ele apenas vai se reescrever por cima,
                    // assim ele passa por todas as anomalias que a ETL já separou
                    for (int i = 0; i < alertasData.size(); i++) {
                        // nesse momento ele vai pegar o macaddress porque eu penso que é a melhor maneira de pegar os dados
                        // do cliente e enviar para o JIRA de um modo mais seguro
                        String macAddress = models.selectMacAddressFromMetricId(alertasData.get(i).get("metric_id").asText());
                        System.out.println("MAC: " + macAddress);
                        try {
                            System.out.println("INDEX: " + i);
                            System.out.println("ALERTAS DATA: " + alertasData.get(i).toString());
                            // aqui ele ja vai mandar os dados tanto para o JIRA
                            models.sendAlertToJira(macAddress, alertasData.get(i).get("title").asText());
                            System.out.println("PASSOU");
                            // tanto salvar no MYSQL que enviou o alerta
                            models.insertAlerta(
                                alertasData.get(i).get("metric_id").asText(), // ASTEXT()???
                                alertasData.get(i).get("alert_type").asInt(),
                                alertasData.get(i).get("description").asText()
                            );

                        } catch (RuntimeException e) {
                            System.out.println("ERRO");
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