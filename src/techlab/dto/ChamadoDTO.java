package techlab.dto;

import java.time.LocalDate;

import techlab.model.ChamadoSuporte;

/**
 * DTO de chamado: dados prontos para exibição, com o ativo
 * resumido ao seu código de patrimônio.
 */
public final class ChamadoDTO {

    private final int id;
    private final String titulo;
    private final String prioridade;
    private final String status;
    private final LocalDate dataAbertura;
    private final String patrimonioAtivo;

    public ChamadoDTO(int id, String titulo, String prioridade, String status,
                      LocalDate dataAbertura, String patrimonioAtivo) {
        this.id = id;
        this.titulo = titulo;
        this.prioridade = prioridade;
        this.status = status;
        this.dataAbertura = dataAbertura;
        this.patrimonioAtivo = patrimonioAtivo;
    }

    /** Mapeamento Entidade -> DTO. */
    public static ChamadoDTO de(ChamadoSuporte chamado) {
        return new ChamadoDTO(chamado.getId(), chamado.getTitulo(), chamado.getPrioridade(),
                chamado.getStatus(), chamado.getDataAbertura(),
                chamado.getAtivoRelacionado().getCodigoPatrimonio());
    }

    public int getId() { return this.id; }
    public String getTitulo() { return this.titulo; }
    public String getPrioridade() { return this.prioridade; }
    public String getStatus() { return this.status; }
    public LocalDate getDataAbertura() { return this.dataAbertura; }
    public String getPatrimonioAtivo() { return this.patrimonioAtivo; }

    @Override
    public String toString() {
        return String.format("#%-4d %-30s %-7s %-8s %-11s %s",
                this.id, this.titulo, this.prioridade, this.status,
                this.dataAbertura, this.patrimonioAtivo);
    }

    public static String cabecalho() {
        return String.format("%-5s %-30s %-7s %-8s %-11s %s",
                "ID", "TÍTULO", "PRIOR.", "STATUS", "ABERTURA", "ATIVO");
    }
}
