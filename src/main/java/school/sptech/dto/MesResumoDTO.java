package school.sptech.dto;

public class MesResumoDTO {
    private final String mes;
    private final int abaixoMinimo;
    private final int proximoMaximo;
    private final int acimaMaximo;

    public MesResumoDTO(String mes, int abaixoMinimo, int proximoMaximo, int acimaMaximo) {
        this.mes = mes;
        this.abaixoMinimo = abaixoMinimo;
        this.proximoMaximo = proximoMaximo;
        this.acimaMaximo = acimaMaximo;
    }

    public String getMes() { return mes; }
    public int getAbaixoMinimo() { return abaixoMinimo; }
    public int getProximoMaximo() { return proximoMaximo; }
    public int getAcimaMaximo() { return acimaMaximo; }
    public int getTotal() { return abaixoMinimo + proximoMaximo + acimaMaximo; }
}