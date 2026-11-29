package techlab.exception;

/**
 * Exceção de negócio (Checked) lançada quando um chamado de suporte
 * não é localizado.
 */
public class ChamadoNaoEncontradoException extends Exception {

    public ChamadoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
