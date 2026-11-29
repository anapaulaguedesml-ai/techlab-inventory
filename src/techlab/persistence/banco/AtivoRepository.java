package techlab.persistence.banco;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import techlab.exception.PersistenciaException;
import techlab.interfaces.IConexaoBD;
import techlab.interfaces.IPersistencia;
import techlab.model.AtivoTI;
import techlab.model.DispositivoRede;
import techlab.model.EstacaoTrabalho;
import techlab.model.Servidor;
import techlab.persistence.AtivoFactory;

/**
 * Repositório (padrão DAO/Repository) de ativos no banco relacional.
 *
 * Proteção contra SQL Injection: TODAS as consultas usam PreparedStatement
 * com parâmetros "?". Nenhum valor digitado pelo usuário é concatenado no SQL.
 *
 * Herança mapeada como "tabela única": a coluna "tipo" indica a subclasse
 * e as colunas específicas ficam nulas quando não se aplicam.
 */
public class AtivoRepository implements IPersistencia<AtivoTI> {

    private static final String SQL_INSERIR = "INSERT INTO ativos (tipo, codigo_patrimonio, modelo, "
            + "data_aquisicao, status, processador, quantidade_ram, sistema_operacional, "
            + "usuario_alocado, departamento, tipo_dispositivo, quantidade_portas) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_BUSCAR_ID = "SELECT * FROM ativos WHERE id = ?";
    private static final String SQL_LISTAR = "SELECT * FROM ativos ORDER BY id";
    private static final String SQL_ATUALIZAR = "UPDATE ativos SET tipo = ?, codigo_patrimonio = ?, "
            + "modelo = ?, data_aquisicao = ?, status = ?, processador = ?, quantidade_ram = ?, "
            + "sistema_operacional = ?, usuario_alocado = ?, departamento = ?, tipo_dispositivo = ?, "
            + "quantidade_portas = ? WHERE id = ?";
    private static final String SQL_REMOVER = "DELETE FROM ativos WHERE id = ?";

    private final IConexaoBD conexaoBD;

    public AtivoRepository(IConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    @Override
    public AtivoTI salvar(AtivoTI ativo) throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERIR);
             PreparedStatement psId = conn.prepareStatement("SELECT last_insert_rowid()")) {
            this.preencherParametros(ps, ativo);
            ps.executeUpdate();
            // Recupera o ID gerado pelo AUTOINCREMENT nesta mesma conexão
            try (ResultSet chave = psId.executeQuery()) {
                if (chave.next()) {
                    ativo.setId(chave.getInt(1));
                }
            }
            return ativo;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao inserir ativo: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<AtivoTI> buscarPorId(int id) throws PersistenciaException {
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
            throw new PersistenciaException("Erro ao buscar ativo: " + e.getMessage(), e);
        }
    }

    @Override
    public List<AtivoTI> listarTodos() throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        List<AtivoTI> ativos = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ativos.add(this.converter(rs));
            }
            return ativos;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao listar ativos: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean atualizar(AtivoTI ativo) throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        try (PreparedStatement ps = conn.prepareStatement(SQL_ATUALIZAR)) {
            this.preencherParametros(ps, ativo);
            ps.setInt(13, ativo.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao atualizar ativo: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean remover(int id) throws PersistenciaException {
        Connection conn = this.conexaoBD.conectar();
        try (PreparedStatement ps = conn.prepareStatement(SQL_REMOVER)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao remover ativo (verifique se ele possui chamados): "
                    + e.getMessage(), e);
        }
    }

    // ===================== Mapeamento objeto <-> tabela =====================

    /** Preenche os 12 primeiros parâmetros (comuns ao INSERT e ao UPDATE). */
    private void preencherParametros(PreparedStatement ps, AtivoTI ativo) throws SQLException {
        ps.setString(1, ativo.getTipo());
        ps.setString(2, ativo.getCodigoPatrimonio());
        ps.setString(3, ativo.getModelo());
        ps.setString(4, ativo.getDataAquisicao().toString());
        ps.setString(5, ativo.getStatus());
        for (int i = 6; i <= 12; i++) {
            ps.setNull(i, (i == 7 || i == 12) ? Types.INTEGER : Types.VARCHAR);
        }
        if (ativo instanceof Servidor) {
            Servidor s = (Servidor) ativo;
            ps.setString(6, s.getProcessador());
            ps.setInt(7, s.getQuantidadeRAM());
            ps.setString(8, s.getSistemaOperacional());
        } else if (ativo instanceof EstacaoTrabalho) {
            EstacaoTrabalho e = (EstacaoTrabalho) ativo;
            ps.setString(9, e.getUsuarioAlocado());
            ps.setString(10, e.getDepartamento());
        } else if (ativo instanceof DispositivoRede) {
            DispositivoRede d = (DispositivoRede) ativo;
            ps.setString(11, d.getTipoDispositivo());
            ps.setInt(12, d.getQuantidadePortas());
        }
    }

    private AtivoTI converter(ResultSet rs) throws SQLException {
        return AtivoFactory.criar(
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
    }
}
