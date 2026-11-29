package techlab.exception;

/**
 * Exceção base (Checked) para qualquer falha na camada de persistência,
 * seja em arquivo (.csv) ou em banco de dados.
 */
public class PersistenciaException extends Exception {

    public PersistenciaException(String mensagem) {
        super(mensagem);
    }

    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
