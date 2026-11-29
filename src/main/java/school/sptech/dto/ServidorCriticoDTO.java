package school.sptech.dto;

public class ServidorCriticoDTO {
    private final String servidor;
    private final String macAddress;
    private final int totalAlertas;
    private final int criticos;

    public ServidorCriticoDTO(String servidor, String macAddress, int totalAlertas, int criticos) {
        this.servidor = servidor;
        this.macAddress = macAddress;
        this.totalAlertas = totalAlertas;
        this.criticos = criticos;
    }

    public String getServidor() { return servidor; }
    public String getMacAddress() { return macAddress; }
    public int getTotalAlertas() { return totalAlertas; }
    public int getCriticos() { return criticos; }
}