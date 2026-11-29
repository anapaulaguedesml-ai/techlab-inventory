package techlab.persistence.banco;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import techlab.exception.FalhaConexaoBDException;
import techlab.interfaces.IConexaoBD;

/**
 * Implementação de IConexaoBD para SQLite.
 * Mantém uma única conexão aberta (reaproveitada pelos repositórios)
 * e cria as tabelas automaticamente na primeira execução.
 */
public class ConexaoSQLite implements IConexaoBD {

    private static final String DRIVER = "org.sqlite.JDBC";

    private final String url;
    private Connection conexao;

    public ConexaoSQLite(String caminhoArquivoBanco) {
        File arquivo = new File(caminhoArquivoBanco);
        if (arquivo.getParentFile() != null) {
            arquivo.getParentFile().mkdirs();
        }
        this.url = "jdbc:sqlite:" + caminhoArquivoBanco;
    }

    @Override
    public Connection conectar() throws FalhaConexaoBDException {
        try {
            if (this.conexao != null && !this.conexao.isClosed()) {
                return this.conexao;
            }
            Class.forName(DRIVER);
            this.conexao = DriverManager.getConnection(this.url);
            try (Statement st = this.conexao.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON"); // SQLite só respeita FOREIGN KEY com isso ligado
            }
            this.criarTabelas();
            return this.conexao;
        } catch (ClassNotFoundException e) {
            throw new FalhaConexaoBDException("Driver do SQLite não encontrado. "
                    + "Verifique se o arquivo lib/sqlite-jdbc.jar existe.", e);
        } catch (SQLException e) {
            throw new FalhaConexaoBDException("Não foi possível conectar ao banco: " + e.getMessage(), e);
        } catch (LinkageError e) {
            // Ex: driver incompleto ou de versão incompatível
            throw new FalhaConexaoBDException("Driver do SQLite inválido: " + e.getMessage(), e);
        }
    }

    @Override
    public void desconectar() {
        try {
            if (this.conexao != null && !this.conexao.isClosed()) {
                this.conexao.close();
            }
        } catch (SQLException e) {
            System.out.println("Aviso: erro ao fechar a conexão: " + e.getMessage());
        } finally {
            this.conexao = null;
        }
    }

    private void criarTabelas() throws SQLException {
        String sqlAtivos = "CREATE TABLE IF NOT EXISTS ativos ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "tipo TEXT NOT NULL, "
                + "codigo_patrimonio TEXT NOT NULL UNIQUE, "
                + "modelo TEXT NOT NULL, "
                + "data_aquisicao TEXT NOT NULL, "
                + "status TEXT NOT NULL, "
                + "processador TEXT, "
                + "quantidade_ram INTEGER, "
                + "sistema_operacional TEXT, "
                + "usuario_alocado TEXT, "
                + "departamento TEXT, "
                + "tipo_dispositivo TEXT, "
                + "quantidade_portas INTEGER)";

        String sqlChamados = "CREATE TABLE IF NOT EXISTS chamados ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "titulo TEXT NOT NULL, "
                + "descricao TEXT NOT NULL, "
                + "prioridade TEXT NOT NULL, "
                + "data_abertura TEXT NOT NULL, "
                + "status TEXT NOT NULL, "
                + "ativo_id INTEGER NOT NULL, "
                + "FOREIGN KEY (ativo_id) REFERENCES ativos(id))";

        try (Statement st = this.conexao.createStatement()) {
            st.execute(sqlAtivos);
            st.execute(sqlChamados);
        }
    }
}
