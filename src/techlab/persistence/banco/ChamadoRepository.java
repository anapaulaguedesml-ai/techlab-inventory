package techlab.persistence.banco;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import techlab.exception.PersistenciaException;
import techlab.interfaces.IConexaoBD;
import techlab.interfaces.IPersistencia;
import techlab.model.AtivoTI;
import techlab.model.ChamadoSuporte;
import techlab.persistence.AtivoFactory;

/**
 * Repositório de chamados no banco relacional.
 * Usa JOIN com a tabela de ativos para reconstruir o ativo relacionado.
 * Todas as consultas usam PreparedStatement (proteção contra SQL Injection).
 */
public class ChamadoRepository implements IPersistencia<ChamadoSuporte> {

    private static final String SQL_INSERIR = "INSERT INTO chamados "
            + "(titulo, descricao, prioridade, data_abertura, status, ativo_id) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String SQL_SELECT_BASE = "SELECT c.id AS c_id, c.titulo, c.descricao, c.prioridade, "
            + "c.data_abertura, c.status AS c_status, a.* "
            + "FROM chamados c INNER JOIN ativos a ON a.id = c.ativo_id";
    private static final String SQL_BUSCAR_ID = SQL_SELECT_BASE + " WHERE c.id = ?";
    private static final String SQL_LISTAR = SQL_SELECT_BASE + " ORDER BY c.id";
    private static final String SQL_ATUALIZAR = "UPDATE chamados SET titulo = ?, descricao = ?, "
            + "prioridade = ?, data_abertura = ?, status = ?, ativo_id = ? WHERE id = ?";
    private static final String SQL_REMOVER = "DELETE FROM chamados WHERE id = ?";

    private final IConexaoBD conexaoBD;

    public ChamadoRepository(IConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    @Override
    public ChamadoSuporte salvar(ChamadoSuporte chamado) throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERIR);
             PreparedStatement psId = conn.prepareStatement("SELECT last_insert_rowid()")) {
            this.preencherParametros(ps, chamado);
            ps.executeUpdate();
            // Recupera o ID gerado pelo AUTOINCREMENT nesta mesma conexão
            try (ResultSet chave = psId.executeQuery()) {
                if (chave.next()) {
                    chamado.setId(chave.getInt(1));
                }
            }
            return chamado;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao inserir chamado: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<ChamadoSuporte> buscarPorId(int id) throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        try (PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(this.converter(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao buscar chamado: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ChamadoSuporte> listarTodos() throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        List<ChamadoSuporte> chamados = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                chamados.add(this.converter(rs));
            }
            return chamados;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar chamados: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean atualizar(ChamadoSuporte chamado) throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        try (PreparedStatement ps = conn.prepareStatement(SQL_ATUALIZAR)) {
            this.preencherParametros(ps, chamado);
            ps.setInt(7, chamado.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar chamado: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean remover(int id) throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        try (PreparedStatement ps = conn.prepareStatement(SQL_REMOVER)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao remover chamado: " + e.getMessage(), e);
        }
    }

    private void preencherParametros(PreparedStatement ps, ChamadoSuporte c) throws SQLException {
        ps.setString(1, c.getTitulo());
        ps.setString(2, c.getDescricao());
        ps.setString(3, c.getPrioridade());
        ps.setString(4, c.getDataAbertura().toString());
        ps.setString(5, c.getStatus());
        ps.setInt(6, c.getAtivoRelacionado().getId());
    }

    private ChamadoSuporte converter(ResultSet rs) throws SQLException {
        AtivoTI ativo = AtivoFactory.criar(
                rs.getInt("id"),
                rs.getString("tipo"),
                rs.getString("codigo_patrimonio"),
                rs.getString("modelo"),
                LocalDate.parse(rs.getString("data_aquisicao")),
                rs.getString("status"),
                rs.getString("processador"),
                rs.getInt("quantidade_ram"),
                rs.getString("sistema_operacional"),
                rs.getString("usuario_alocado"),
                rs.getString("departamento"),
                rs.getString("tipo_dispositivo"),
                rs.getInt("quantidade_portas"));
        return new ChamadoSuporte(
                rs.getInt("c_id"),
                rs.getString("titulo"),
                rs.getString("descricao"),
                rs.getString("prioridade"),
                LocalDate.parse(rs.getString("data_abertura")),
                rs.getString("c_status"),
                ativo);
    }
}
