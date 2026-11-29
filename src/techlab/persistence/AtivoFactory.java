package techlab.persistence;

import java.time.LocalDate;

import techlab.model.AtivoTI;
import techlab.model.DispositivoRede;
import techlab.model.EstacaoTrabalho;
import techlab.model.Servidor;

/**
 * Fábrica que reconstrói a subclasse correta de AtivoTI a partir dos dados
 * lidos de um arquivo ou de uma linha do banco (coluna "tipo").
 * Centraliza essa lógica para os dois repositórios.
 */
public final class AtivoFactory {

    private AtivoFactory() {
        // classe utilitária: não deve ser instanciada
    }

    public static AtivoTI criar(int id, String tipo, String patrimonio, String modelo,
                                LocalDate dataAquisicao, String status,
                                String processador, int quantidadeRAM, String sistemaOperacional,
                                String usuarioAlocado, String departamento,
                                String tipoDispositivo, int quantidadePortas) {
        switch (tipo) {
            case Servidor.TIPO:
                return new Servidor(id, patrimonio, modelo, dataAquisicao, status,
                        processador, quantidadeRAM, sistemaOperacional);
            case EstacaoTrabalho.TIPO:
                return new EstacaoTrabalho(id, patrimonio, modelo, dataAquisicao, status,
                        usuarioAlocado, departamento);
            case DispositivoRede.TIPO:
                return new DispositivoRede(id, patrimonio, modelo, dataAquisicao, status,
                        tipoDispositivo, quantidadePortas);
            default:
                throw new IllegalArgumentException("Tipo de ativo desconhecido: " + tipo);
        }
    }
}
