package techlab.dto;

import techlab.model.AtivoTI;

/**
 * DTO (Data Transfer Object) de ativo: uma "fotografia" somente leitura,
 * com os dados já prontos para exibição em relatórios.
 * Não expõe a entidade nem permite alterar seu estado.
 */
public final class AtivoDTO {

    private final int id;
    private final String tipo;
    private final String codigoPatrimonio;
    private final String modelo;
    private final String status;
    private final double custoMensal;
    private final boolean emGarantia;

    public AtivoDTO(int id, String tipo, String codigoPatrimonio, String modelo,
                    String status, double custoMensal, boolean emGarantia) {
        this.id = id;
        this.tipo = tipo;
        this.codigoPatrimonio = codigoPatrimonio;
        this.modelo = modelo;
        this.status = status;
        this.custoMensal = custoMensal;
        this.emGarantia = emGarantia;
    }

    /** Mapeamento Entidade -> DTO. */
    public static AtivoDTO de(AtivoTI ativo) {
        return new AtivoDTO(ativo.getId(), ativo.getTipo(), ativo.getCodigoPatrimonio(),
                ativo.getModelo(), ativo.getStatus(), ativo.calcularCustoManutencaoMensal(),
                ativo.possuiGarantia());
    }

    public int getId() { return this.id; }
    public String getTipo() { return this.tipo; }
    public String getCodigoPatrimonio() { return this.codigoPatrimonio; }
    public String getModelo() { return this.modelo; }
    public String getStatus() { return this.status; }
    public double getCustoMensal() { return this.custoMensal; }
    public boolean isEmGarantia() { return this.emGarantia; }

    @Override
    public String toString() {
        return String.format("%-4d %-17s %-11s %-22s %-14s R$ %9.2f   %s",
                this.id, this.tipo, this.codigoPatrimonio, this.modelo, this.status,
                this.custoMensal, this.emGarantia ? "Sim" : "Não");
    }

    public static String cabecalho() {
        return String.format("%-4s %-17s %-11s %-22s %-14s %12s   %s",
                "ID", "TIPO", "PATRIMÔNIO", "MODELO", "STATUS", "CUSTO/MÊS", "GARANTIA");
    }
}
