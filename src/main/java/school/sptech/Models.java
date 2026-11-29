package school.sptech;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import school.sptech.config.Jira;
import school.sptech.dto.ComponenteResumoDTO;
import school.sptech.dto.MesResumoDTO;
import school.sptech.dto.ServidorCriticoDTO;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class Models {

// ----------------------------------- MYSQL -------------------------------------------------------------

    Dev conexao = new Dev();
    JdbcTemplate jdbcTemplate = new JdbcTemplate(conexao.getConexao());

    public void insertAlerta(String metricaId, Integer tipo, String descricao) {
        UUID uuid = UUID.randomUUID();
        // Mapeia prioridade conforme init.sql (NOT NULL): 3 para crítico (1), 2 para próximo (0), 1 para abaixo (-1)
        int prioridade = (tipo != null && tipo == 1) ? 3 : (tipo != null && tipo == 0) ? 2 : 1;

        String sql = """
                INSERT INTO voltix.alerta (id, metrica_id, prioridade, tipo, descricao, enviado_em)
                VALUES (?, ?, ?, ?, ?, ?);
                """;

        LocalDateTime dateTime = LocalDateTime.now();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");

        jdbcTemplate.update(sql,
                uuid.toString(),
                metricaId,
                prioridade,
                tipo,
                descricao,
                dateTime.format(format)
        );
    }

    public List<String> listAllIdEmpresa() {
        String sql = """
                SELECT empresa.id FROM voltix.empresa
                WHERE deletado_em IS NULL
                """;

        return jdbcTemplate.queryForList(sql, String.class);
    }

    public String selectNomeEmpresa(String empresaId) {
        String sql = """
                SELECT COALESCE(nome_fantasia, razao_social, id)
                FROM voltix.empresa
                WHERE id = ?
                LIMIT 1
                """;
        try {
            return jdbcTemplate.queryForObject(sql, String.class, empresaId);
        } catch (EmptyResultDataAccessException e) {
            return empresaId;
        }
    }

    public String selectEmailFromMacAddress(String macAddress) {
        String sql = """
                SELECT contato.email
                FROM voltix.contato
                JOIN voltix.empresa
                ON contato.empresa_id = empresa.id
                JOIN voltix.instancia
                ON empresa.id = instancia.empresa_id
                WHERE instancia.endereco_mac = ?
                LIMIT 1
                """;
        String email = jdbcTemplate.queryForObject(sql, String.class, macAddress);
        return email.trim().toLowerCase();
    }

    public String selectUrlFromMacAddress(String macAddress) {
        String sql = """
                SELECT contato.url
                FROM voltix.contato
                JOIN voltix.empresa
                ON contato.empresa_id = empresa.id
                JOIN voltix.instancia
                ON empresa.id = instancia.empresa_id
                WHERE instancia.endereco_mac = ?
                LIMIT 1
                """;
        String url = jdbcTemplate.queryForObject(sql, String.class, macAddress);
        return url.trim().toLowerCase();
    }

    public String selectMacAddressFromMetricId(String metricId) {
        String sql = """
                SELECT instancia.endereco_mac
                FROM voltix.instancia
                JOIN voltix.metrica
                ON metrica.instancia_id = instancia.id
                WHERE metrica.id = ?
                LIMIT 1
                """;
        try {
            return jdbcTemplate.queryForObject(sql, String.class, metricId);
        } catch (EmptyResultDataAccessException e) {
            e.printStackTrace();
            return null;
        }
    }

// ----------------------------------- CONSULTAS DO RELATÓRIO EXECUTIVO ----------------------------------

    public int countAlertasMes(String empresaId, int mesesAtras) {
        String sql = """
                SELECT COUNT(a.id)
                FROM voltix.alerta a
                JOIN voltix.metrica m ON a.metrica_id = m.id
                JOIN voltix.instancia i ON m.instancia_id = i.id
                WHERE i.empresa_id = ?
                  AND YEAR(a.criado_em) = YEAR(DATE_SUB(CURDATE(), INTERVAL ? MONTH))
                  AND MONTH(a.criado_em) = MONTH(DATE_SUB(CURDATE(), INTERVAL ? MONTH))
                """;
        Integer total = jdbcTemplate.queryForObject(sql, Integer.class, empresaId, mesesAtras, mesesAtras);
        return total != null ? total : 0;
    }

    public List<ComponenteResumoDTO> listarAlertasPorComponenteMesAtual(String empresaId, int totalMesAtual) {
        String sql = """
                SELECT
                    CASE e.nome
                        WHEN 'cpu_use_percent' THEN 'CPU'
                        WHEN 'ram_use_percent' THEN 'RAM'
                        WHEN 'disk_use_percent' THEN 'Disco'
                        WHEN 'network_received' THEN 'Download'
                        WHEN 'network_sent' THEN 'Upload'
                        ELSE c.tipo
                    END AS componente,
                    COUNT(a.id) AS total
                FROM voltix.alerta a
                JOIN voltix.metrica m ON a.metrica_id = m.id
                JOIN voltix.instancia i ON m.instancia_id = i.id
                JOIN voltix.especificacao e ON m.especificacao_id = e.id
                JOIN voltix.componente c ON e.componente_id = c.id
                WHERE i.empresa_id = ?
                  AND YEAR(a.criado_em) = YEAR(CURDATE())
                  AND MONTH(a.criado_em) = MONTH(CURDATE())
                GROUP BY componente
                """;

        Map<String, Integer> mapaTotais = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            mapaTotais.put(rs.getString("componente"), rs.getInt("total"));
        }, empresaId);

        String[] ordem = {"CPU", "RAM", "Disco", "Download", "Upload"};
        String[] cores = {"#0e87a5", "#1e5aa8", "#ed7d31", "#ff9233", "#eb1e4b"};

        List<ComponenteResumoDTO> lista = new ArrayList<>();
        for (int idx = 0; idx < ordem.length; idx++) {
            int qtd = mapaTotais.getOrDefault(ordem[idx], 0);
            double pct = totalMesAtual > 0 ? (qtd * 100.0) / totalMesAtual : 0.0;
            lista.add(new ComponenteResumoDTO(ordem[idx], qtd, pct, cores[idx]));
        }
        return lista;
    }

    public List<MesResumoDTO> listarDistribuicaoUltimos4Meses(String empresaId) {
        String sql = """
                SELECT
                    YEAR(a.criado_em) AS ano,
                    MONTH(a.criado_em) AS mes,
                    SUM(CASE WHEN a.tipo = -1 THEN 1 ELSE 0 END) AS abaixo_min,
                    SUM(CASE WHEN a.tipo = 0 THEN 1 ELSE 0 END) AS prox_max,
                    SUM(CASE WHEN a.tipo = 1 THEN 1 ELSE 0 END) AS acima_max
                FROM voltix.alerta a
                JOIN voltix.metrica m ON a.metrica_id = m.id
                JOIN voltix.instancia i ON m.instancia_id = i.id
                WHERE i.empresa_id = ?
                  AND a.criado_em >= DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 3 MONTH), '%Y-%m-01')
                GROUP BY YEAR(a.criado_em), MONTH(a.criado_em)
                """;

        Map<String, int[]> mapaMeses = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            String chave = rs.getInt("ano") + "-" + rs.getInt("mes");
            mapaMeses.put(chave, new int[]{
                    rs.getInt("abaixo_min"),
                    rs.getInt("prox_max"),
                    rs.getInt("acima_max")
            });
        }, empresaId);

        Locale ptBr = Locale.of("pt", "BR");
        List<MesResumoDTO> resultado = new ArrayList<>();
        LocalDate hoje = LocalDate.now();

        for (int i = 3; i >= 0; i--) {
            LocalDate ref = hoje.minusMonths(i);
            String chave = ref.getYear() + "-" + ref.getMonthValue();
            String nomeMes = ref.getMonth().getDisplayName(TextStyle.FULL, ptBr);
            nomeMes = nomeMes.substring(0, 1).toUpperCase() + nomeMes.substring(1);

            int[] vals = mapaMeses.getOrDefault(chave, new int[]{0, 0, 0});
            resultado.add(new MesResumoDTO(nomeMes, vals[0], vals[1], vals[2]));
        }
        return resultado;
    }

    public List<ServidorCriticoDTO> listarServidoresCriticosMesAtual(String empresaId) {
        String sql = """
                SELECT
                    COALESCE(NULLIF(i.nome, ''), i.descricao) AS servidor,
                    i.endereco_mac AS mac,
                    COUNT(a.id) AS total,
                    SUM(CASE WHEN a.tipo = 1 THEN 1 ELSE 0 END) AS criticos
                FROM voltix.alerta a
                JOIN voltix.metrica m ON a.metrica_id = m.id
                JOIN voltix.instancia i ON m.instancia_id = i.id
                WHERE i.empresa_id = ?
                  AND YEAR(a.criado_em) = YEAR(CURDATE())
                  AND MONTH(a.criado_em) = MONTH(CURDATE())
                GROUP BY i.id, servidor, i.endereco_mac
                ORDER BY criticos DESC, total DESC
                LIMIT 5
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new ServidorCriticoDTO(
                rs.getString("servidor"),
                rs.getString("mac"),
                rs.getInt("total"),
                rs.getInt("criticos")
        ), empresaId);
    }

// ----------------------------------- AWS S3 -------------------------------------------------------------

    public JsonNode lerJsonS3(
            S3Client s3,
            String bucket,
            String chave
    ) throws Exception {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .build();

        try (ResponseInputStream<GetObjectResponse> input = s3.getObject(request)) {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readTree(input);
        }
    }

    public void moverArquivoS3(
            S3Client s3,
            String bucketOrigem,
            String keyOrigem,
            String bucketDestino,
            String keyDestino
    ) {
        try {
            s3.copyObject(CopyObjectRequest.builder()
                    .sourceBucket(bucketOrigem)
                    .sourceKey(keyOrigem)
                    .destinationBucket(bucketDestino)
                    .destinationKey(keyDestino)
                    .build()
            );
        } catch (RuntimeException e) {
            System.err.println("Erro ao copiar arquivo S3: " + e.getMessage());
            e.printStackTrace();
        }

        try {
            s3.deleteObject(
                    DeleteObjectRequest.builder()
                            .bucket(bucketOrigem)
                            .key(keyOrigem)
                            .build()
            );
        } catch (RuntimeException e) {
            System.err.println("Erro ao deletar arquivo S3 de origem: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void enviarPdfS3(
            S3Client s3,
            String bucket,
            String keyDestino,
            byte[] pdfBytes
    ) {
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(keyDestino)
                .contentType("application/pdf")
                .build();

        s3.putObject(putRequest, RequestBody.fromBytes(pdfBytes));
        System.out.println("PDF enviado para o bucket S3 com sucesso: " + keyDestino);
    }

// ----------------------------------- JIRA -------------------------------------------------------------

    public void sendAlertToJira(String macAddress, String title) {
        String baseUrl = selectUrlFromMacAddress(macAddress);
        String email = selectEmailFromMacAddress(macAddress);
        String apiToken = "ATATT3xFfGF01k0Pbo0BM3KMIw7RlBQY0PfkHSyDAzky6vzwNEna6JDM-PFG34cI0HIaZ3EKEFcOT6WJxmCjShT-4dTdxa9RQY8MYm9hnlW-_PN1uuobeGKoICPwCf7Vub_vulbVk-l_1q0oBXVPUdlEjVc88t52bv3GnJ6GHVTvWgO-nt1G6BA=5344F72D";

        Jira jira = new Jira(baseUrl, email, apiToken);

        try {
            String response = jira.createIssue(
                    "KAN",
                    title,
                    "Task"
            );
            System.out.println(response);
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }
}