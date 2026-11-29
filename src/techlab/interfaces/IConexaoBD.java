package techlab.interfaces;

import java.sql.Connection;

import techlab.exception.FalhaConexaoBDException;

/**
 * Contrato desacoplado para fornecedores de conexão com banco de dados.
 * Permite trocar SQLite por MySQL/PostgreSQL sem alterar os repositórios.
 */
public interface IConexaoBD {

    Connection conectar() throws FalhaConexaoBDException;

    void desconectar();
}
