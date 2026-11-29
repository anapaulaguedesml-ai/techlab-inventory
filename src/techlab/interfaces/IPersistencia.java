package techlab.interfaces;

import java.util.List;
import java.util.Optional;

import techlab.exception.PersistenciaException;

/**
 * Contrato genérico de persistência (CRUD).
 * Implementado tanto pelos repositórios em arquivo (.csv)
 * quanto pelos repositórios em banco de dados (SQLite).
 *
 * @param <T> tipo da entidade persistida
 */
public interface IPersistencia<T> {

    /** Create: grava a entidade e devolve a mesma instância já com o ID gerado. */
    T salvar(T entidade) throws PersistenciaException;

    /** Read: busca pelo ID. Optional vazio se não existir. */
    Optional<T> buscarPorId(int id) throws PersistenciaException;

    /** Read: lista todos os registros. */
    List<T> listarTodos() throws PersistenciaException;

    /** Update: retorna true se algum registro foi alterado. */
    boolean atualizar(T entidade) throws PersistenciaException;

    /** Delete: retorna true se algum registro foi removido. */
    boolean remover(int id) throws PersistenciaException;
}
