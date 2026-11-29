package school.sptech.dto;

public class ComponenteResumoDTO {
    private final String nome;
    private final int total;
    private final double percentual;
    private final String cor;

    public ComponenteResumoDTO(String nome, int total, double percentual, String cor) {
        this.nome = nome;
        this.total = total;
        this.percentual = percentual;
        this.cor = cor;
    }

    public String getNome() { return nome; }
    public int getTotal() { return total; }
    public double getPercentual() { return percentual; }
    public String getCor() { return cor; }
}