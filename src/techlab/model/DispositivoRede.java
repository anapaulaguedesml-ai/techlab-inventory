package techlab.model;

import java.time.LocalDate;

/**
 * Dispositivo de rede: switch, roteador, access point, firewall etc.
 */
public class DispositivoRede extends AtivoTI {

    public static final String TIPO = "Dispositivo Rede";

    private String tipoDispositivo;
    private int quantidadePortas;

    public DispositivoRede(int id, String codigoPatrimonio, String modelo, LocalDate dataAquisicao,
                           String status, String tipoDispositivo, int quantidadePortas) {
        super(id, codigoPatrimonio, modelo, dataAquisicao, status);
        this.setTipoDispositivo(tipoDispositivo);
        this.setQuantidadePortas(quantidadePortas);
    }

    /** R$ 50,00 por porta (regra definida na Aula 06). */
    @Override
    public double calcularCustoManutencaoMensal() {
        return 50.0 * this.quantidadePortas;
    }

    @Override
    public String getTipo() {
        return TIPO;
    }

    /** Comportamento exclusivo desta especialização. */
    public void testarPortas() {
        System.out.println("Iniciando varredura em " + this.quantidadePortas
                + " portas do " + this.tipoDispositivo + " " + this.getModelo() + "...");
    }

    public String getTipoDispositivo() { return this.tipoDispositivo; }
    public int getQuantidadePortas() { return this.quantidadePortas; }

    public void setTipoDispositivo(String tipoDispositivo) {
        if (tipoDispositivo == null || tipoDispositivo.trim().isEmpty()) {
            throw new IllegalArgumentException("Tipo de dispositivo é obrigatório.");
        }
        this.tipoDispositivo = tipoDispositivo.trim();
    }

    public void setQuantidadePortas(int quantidadePortas) {
        if (quantidadePortas <= 0) {
            throw new IllegalArgumentException("Quantidade de portas deve ser positiva.");
        }
        this.quantidadePortas = quantidadePortas;
    }

    @Override
    public String toString() {
        return super.toString() + String.format("%n      -> Tipo: %s | Portas: %d",
                this.tipoDispositivo, this.quantidadePortas);
    }
}
