package techlab.exception;

/**
 * Exceção (Checked) lançada quando não é possível abrir ou utilizar
 * a conexão com o banco de dados.
 */
public class FalhaConexaoBDException extends PersistenciaException {

    public FalhaConexaoBDException(String mensagem) {
        super(mensagem);
    }

    public FalhaConexaoBDException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
