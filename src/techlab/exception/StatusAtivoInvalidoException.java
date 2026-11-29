package techlab.exception;

/**
 * Exceção de regra de negócio (Unchecked) lançada quando se tenta
 * atribuir um status inválido a um ativo, ou fazer uma transição proibida
 * (ex: tirar um ativo do estado "Descartado").
 */
public class StatusAtivoInvalidoException extends RuntimeException {

    public StatusAtivoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
