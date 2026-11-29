package techlab.model;

import java.time.LocalDate;
import java.util.Objects;

import techlab.exception.StatusAtivoInvalidoException;

/**
 * Classe abstrata base de todos os ativos de TI.
 * Não pode ser instanciada diretamente: um ativo é sempre algo específico
 * (Servidor, EstacaoTrabalho, DispositivoRede).
 *
 * Encapsulamento "blindado": todo dado passa pelos setters,
 * que lançam exceção diante de valores inválidos.
 */
public abstract class AtivoTI {

    public static final String STATUS_ATIVO = "Ativo";
    public static final String STATUS_MANUTENCAO = "Em Manutenção";
    public static final String STATUS_DESCARTADO = "Descartado";

    private int id;
    private String codigoPatrimonio;
    private String modelo;
    private LocalDate dataAquisicao;
    private String status;

    /**
     * Construtor completo. Use id = 0 para um ativo novo (o ID definitivo
     * é atribuído pela camada de persistência ao salvar).
     */
    public AtivoTI(int id, String codigoPatrimonio, String modelo,
                   LocalDate dataAquisicao, String status) {
        if (id < 0) {
            throw new IllegalArgumentException("ID não pode ser negativo.");
        }
        this.id = id;
        this.setCodigoPatrimonio(codigoPatrimonio);
        this.setModelo(modelo);
        this.setDataAquisicao(dataAquisicao);
        this.setStatus(status);
    }

    /** Construtor simplificado (sobrecarga): ativo novo, adquirido hoje e com status "Ativo". */
    public AtivoTI(String codigoPatrimonio, String modelo) {
        this(0, codigoPatrimonio, modelo, LocalDate.now(), STATUS_ATIVO);
    }

    // ===================== Métodos abstratos =====================

    /** Cada tipo de ativo define sua própria regra de custo. */
    public abstract double calcularCustoManutencaoMensal();

    /** Nome do tipo de ativo (usado em relatórios e na persistência). */
    public abstract String getTipo();

    // ===================== Regras de negócio =====================

    /** O ativo responde sobre a própria garantia: menos de 3 anos de uso. */
    public boolean possuiGarantia() {
        return this.dataAquisicao.plusYears(3).isAfter(LocalDate.now());
    }

    public boolean isDescartado() {
        return STATUS_DESCARTADO.equals(this.status);
    }

    // ===================== Getters =====================

    public int getId() { return this.id; }
    public String getCodigoPatrimonio() { return this.codigoPatrimonio; }
    public String getModelo() { return this.modelo; }
    public LocalDate getDataAquisicao() { return this.dataAquisicao; }
    public String getStatus() { return this.status; }

    // ===================== Setters com validação =====================

    public void setId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID deve ser positivo.");
        }
        this.id = id;
    }

    public void setCodigoPatrimonio(String codigoPatrimonio) {
        if (codigoPatrimonio == null || codigoPatrimonio.trim().isEmpty()) {
            throw new IllegalArgumentException("Código de patrimônio é obrigatório.");
        }
        this.codigoPatrimonio = codigoPatrimonio.trim().toUpperCase();
    }

    public void setModelo(String modelo) {
        if (modelo == null || modelo.trim().isEmpty()) {
            throw new IllegalArgumentException("Modelo é obrigatório.");
        }
        this.modelo = modelo.trim();
    }

    public void setDataAquisicao(LocalDate dataAquisicao) {
        if (dataAquisicao == null) {
            throw new IllegalArgumentException("Data de aquisição é obrigatória.");
        }
        if (dataAquisicao.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Data de aquisição não pode estar no futuro.");
        }
        this.dataAquisicao = dataAquisicao;
    }

    /**
     * Aceita apenas "Ativo", "Em Manutenção" ou "Descartado".
     * Invariante: um ativo descartado chegou ao fim do ciclo de vida
     * e não pode mais mudar de status.
     */
    public void setStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new StatusAtivoInvalidoException("Status é obrigatório.");
        }
        String novoStatus = status.trim();
        switch (novoStatus) {
            case STATUS_ATIVO:
            case STATUS_MANUTENCAO:
            case STATUS_DESCARTADO:
                break;
            default:
                throw new StatusAtivoInvalidoException("Status '" + novoStatus
                        + "' é inválido. Use: Ativo, Em Manutenção ou Descartado.");
        }
        if (this.isDescartado() && !STATUS_DESCARTADO.equals(novoStatus)) {
            throw new StatusAtivoInvalidoException("O ativo " + this.codigoPatrimonio
                    + " foi descartado e não pode mudar de status.");
        }
        this.status = novoStatus;
    }

    // ===================== Métodos de Object =====================

    /** Igualdade lógica: dois ativos são o mesmo se tiverem o mesmo patrimônio. */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || !(obj instanceof AtivoTI)) return false;
        AtivoTI outro = (AtivoTI) obj;
        return Objects.equals(this.codigoPatrimonio, outro.codigoPatrimonio);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.codigoPatrimonio);
    }

    @Override
    public String toString() {
        return String.format("[ID: %d] %-16s | PAT: %-10s | MOD: %-20s | STATUS: %-13s | Aquisição: %s",
                this.id, this.getTipo(), this.codigoPatrimonio, this.modelo,
                this.status, this.dataAquisicao);
    }
}
