package school.sptech.dto;

public class AlertaRelatorioDTO {
    private String metricId;
    private String macAddress;
    private String titulo;
    private String descricao;

    public AlertaRelatorioDTO(String metricId, String macAddress, String titulo, String descricao) {
        this.metricId = metricId;
        this.macAddress = macAddress;
        this.titulo = titulo;
        this.descricao = descricao;
    }

    public String getMetricId() {
        return metricId;
    }

    public String getMacAddress() {
        return macAddress;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }
}