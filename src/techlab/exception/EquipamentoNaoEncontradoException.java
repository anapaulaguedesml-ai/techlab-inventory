package techlab.exception;

/**
 * Exceção de negócio (Checked) lançada quando um ativo de TI
 * não é localizado no inventário.
 */
public class EquipamentoNaoEncontradoException extends Exception {

    public EquipamentoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
