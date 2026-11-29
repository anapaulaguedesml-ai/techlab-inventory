package techlab.model;

import java.time.LocalDate;

/**
 * Servidor: ativo de infraestrutura com processador, memória RAM e sistema operacional.
 */
public class Servidor extends AtivoTI {

    public static final String TIPO = "Servidor";

    private String processador;
    private int quantidadeRAM; // em GB
    private String sistemaOperacional;

    public Servidor(int id, String codigoPatrimonio, String modelo, LocalDate dataAquisicao,
                    String status, String processador, int quantidadeRAM, String sistemaOperacional) {
        super(id, codigoPatrimonio, modelo, dataAquisicao, status);
        this.setProcessador(processador);
        this.setQuantidadeRAM(quantidadeRAM);
        this.setSistemaOperacional(sistemaOperacional);
    }

    /** Custo base + R$ 10,50 por GB de RAM. */
    @Override
    public double calcularCustoManutencaoMensal() {
        return 500.0 + (this.quantidadeRAM * 10.5);
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    public String getProcessador() { return this.processador; }
    public int getQuantidadeRAM() { return this.quantidadeRAM; }
    public String getSistemaOperacional() { return this.sistemaOperacional; }

    public void setProcessador(String processador) {
        if (processador == null || processador.trim().isEmpty()) {
            throw new IllegalArgumentException("Processador é obrigatório.");
        }
        this.processador = processador.trim();
    }

    public void setQuantidadeRAM(int quantidadeRAM) {
        if (quantidadeRAM <= 0) {
            throw new IllegalArgumentException("Quantidade de RAM deve ser positiva.");
        }
        this.quantidadeRAM = quantidadeRAM;
    }

    public void setSistemaOperacional(String sistemaOperacional) {
        if (sistemaOperacional == null || sistemaOperacional.trim().isEmpty()) {
            throw new IllegalArgumentException("Sistema operacional é obrigatório.");
        }
        this.sistemaOperacional = sistemaOperacional.trim();
    }

    @Override
    public String toString() {
        return super.toString() + String.format("%n      -> CPU: %s | RAM: %d GB | SO: %s",
                this.processador, this.quantidadeRAM, this.sistemaOperacional);
    }
}
