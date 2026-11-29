package techlab.model;

import java.time.LocalDate;
import java.util.Objects;

import techlab.interfaces.INotificavel;

/**
 * Chamado de suporte técnico, sempre vinculado a um ativo de TI (associação "tem-um").
 */
public class ChamadoSuporte implements INotificavel {

    public static final String PRIORIDADE_BAIXA = "Baixa";
    public static final String PRIORIDADE_MEDIA = "Média";
    public static final String PRIORIDADE_ALTA = "Alta";

    public static final String STATUS_ABERTO = "Aberto";
    public static final String STATUS_FECHADO = "Fechado";

    private int id;
    private String titulo;
    private String descricao;
    private String prioridade;
    private LocalDate dataAbertura;
    private String status;
    private AtivoTI ativoRelacionado;

    /** Construtor completo (usado também ao carregar do banco/arquivo). */
    public ChamadoSuporte(int id, String titulo, String descricao, String prioridade,
                          LocalDate dataAbertura, String status, AtivoTI ativoRelacionado) {
        if (id < 0) {
            throw new IllegalArgumentException("ID não pode ser negativo.");
        }
        this.id = id;
        this.setTitulo(titulo);
        this.setDescricao(descricao);
        this.setPrioridade(prioridade);
        this.setDataAbertura(dataAbertura);
        this.setStatus(status);
        this.setAtivoRelacionado(ativoRelacionado);
    }

    /** Construtor para abrir um chamado novo hoje (sobrecarga). */
    public ChamadoSuporte(String titulo, String descricao, String prioridade, AtivoTI ativoRelacionado) {
        this(0, titulo, descricao, prioridade, LocalDate.now(), STATUS_ABERTO, ativoRelacionado);
    }

    /** Construtor mínimo: só título e ativo, prioridade Média. */
    public ChamadoSuporte(String titulo, AtivoTI ativoRelacionado) {
        this(titulo, "Sem descrição.", PRIORIDADE_MEDIA, ativoRelacionado);
    }

    /**
     * Regra de negócio aplicada na abertura: chamado de prioridade Alta
     * coloca automaticamente o ativo "Em Manutenção".
     */
    public void aplicarRegrasDeAbertura() {
        if (this.ativoRelacionado.isDescartado()) {
            throw new IllegalStateException("Não é possível abrir chamado para um ativo descartado.");
        }
        if (PRIORIDADE_ALTA.equals(this.prioridade)) {
            this.ativoRelacionado.setStatus(AtivoTI.STATUS_MANUTENCAO);
            this.enviarNotificacao("Prioridade ALTA: ativo " + this.ativoRelacionado.getCodigoPatrimonio()
                    + " colocado em manutenção.");
        }
        this.enviarNotificacao("Chamado aberto: \"" + this.titulo + "\" para o ativo "
                + this.ativoRelacionado.getCodigoPatrimonio() + ".");
    }

    public void fechar() {
        if (STATUS_FECHADO.equals(this.status)) {
            throw new IllegalStateException("O chamado #" + this.id + " já está fechado.");
        }
        this.status = STATUS_FECHADO;
        this.enviarNotificacao("Chamado #" + this.id + " fechado.");
    }

    @Override
    public void enviarNotificacao(String mensagem) {
        System.out.println("[ALERTA SERVICE DESK] " + mensagem);
    }

    // ===================== Getters =====================

    public int getId() { return this.id; }
    public String getTitulo() { return this.titulo; }
    public String getDescricao() { return this.descricao; }
    public String getPrioridade() { return this.prioridade; }
    public LocalDate getDataAbertura() { return this.dataAbertura; }
    public String getStatus() { return this.status; }
    public AtivoTI getAtivoRelacionado() { return this.ativoRelacionado; }

    /** Peso numérico da prioridade, usado para ordenação (Alta primeiro). */
    public int getPesoPrioridade() {
        switch (this.prioridade) {
            case PRIORIDADE_ALTA: return 3;
            case PRIORIDADE_MEDIA: return 2;
            default: return 1;
        }
    }

    // ===================== Setters com validação =====================

    public void setId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID deve ser positivo.");
        }
        this.id = id;
    }

    public void setTitulo(String titulo) {
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new IllegalArgumentException("Título do chamado é obrigatório.");
        }
        this.titulo = titulo.trim();
    }

    public void setDescricao(String descricao) {
        if (descricao == null || descricao.trim().isEmpty()) {
            throw new IllegalArgumentException("Descrição do chamado é obrigatória.");
        }
        this.descricao = descricao.trim();
    }

    public void setPrioridade(String prioridade) {
        if (PRIORIDADE_BAIXA.equals(prioridade) || PRIORIDADE_MEDIA.equals(prioridade)
                || PRIORIDADE_ALTA.equals(prioridade)) {
            this.prioridade = prioridade;
        } else {
            throw new IllegalArgumentException("Prioridade '" + prioridade
                    + "' inválida. Use: Baixa, Média ou Alta.");
        }
    }

    public void setDataAbertura(LocalDate dataAbertura) {
        if (dataAbertura == null) {
            throw new IllegalArgumentException("Data de abertura é obrigatória.");
        }
        this.dataAbertura = dataAbertura;
    }

    public void setStatus(String status) {
        if (STATUS_ABERTO.equals(status) || STATUS_FECHADO.equals(status)) {
            this.status = status;
        } else {
            throw new IllegalArgumentException("Status de chamado inválido: " + status);
        }
    }

    public void setAtivoRelacionado(AtivoTI ativoRelacionado) {
        if (ativoRelacionado == null) {
            throw new IllegalArgumentException("O chamado deve estar vinculado a um ativo.");
        }
        this.ativoRelacionado = ativoRelacionado;
    }

    // ===================== Métodos de Object =====================

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || !(obj instanceof ChamadoSuporte)) return false;
        ChamadoSuporte outro = (ChamadoSuporte) obj;
        return this.id == outro.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    @Override
    public String toString() {
        return String.format("CHAMADO #%d - %s | %s | %s | Aberto em %s | Ativo: %s (%s)%n      -> %s",
                this.id, this.titulo, this.prioridade, this.status, this.dataAbertura,
                this.ativoRelacionado.getCodigoPatrimonio(), this.ativoRelacionado.getModelo(),
                this.descricao);
    }
}
