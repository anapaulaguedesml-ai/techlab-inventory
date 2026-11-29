package techlab.model;

import java.time.LocalDate;

/**
 * Estação de trabalho: computador alocado a um usuário de um departamento.
 */
public class EstacaoTrabalho extends AtivoTI {

    public static final String TIPO = "Estação Trabalho";

    private String usuarioAlocado;
    private String departamento;

    public EstacaoTrabalho(int id, String codigoPatrimonio, String modelo, LocalDate dataAquisicao,
                           String status, String usuarioAlocado, String departamento) {
        super(id, codigoPatrimonio, modelo, dataAquisicao, status);
        this.setUsuarioAlocado(usuarioAlocado);
        this.setDepartamento(departamento);
    }

    /** Custo fixo mensal por estação. */
    @Override
    public double calcularCustoManutencaoMensal() {
        return 120.0;
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    public String getUsuarioAlocado() { return this.usuarioAlocado; }
    public String getDepartamento() { return this.departamento; }

    public void setUsuarioAlocado(String usuarioAlocado) {
        if (usuarioAlocado == null || usuarioAlocado.trim().isEmpty()) {
            throw new IllegalArgumentException("Usuário alocado é obrigatório.");
        }
        this.usuarioAlocado = usuarioAlocado.trim();
    }

    public void setDepartamento(String departamento) {
        if (departamento == null || departamento.trim().isEmpty()) {
            throw new IllegalArgumentException("Departamento é obrigatório.");
        }
        this.departamento = departamento.trim();
    }

    @Override
    public String toString() {
        return super.toString() + String.format("%n      -> Usuário: %s | Depto: %s",
                this.usuarioAlocado, this.departamento);
    }
}
