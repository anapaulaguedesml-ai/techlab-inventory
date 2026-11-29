package techlab.persistence.arquivo;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import techlab.exception.PersistenciaException;
import techlab.interfaces.IPersistencia;
import techlab.model.AtivoTI;
import techlab.model.ChamadoSuporte;

/**
 * Persistência de chamados em arquivo .csv.
 * O ativo relacionado é gravado apenas pelo seu ID (chave estrangeira)
 * e reconstruído a partir do repositório de ativos na leitura.
 *
 * Formato: id;titulo;descricao;prioridade;dataAbertura;status;idAtivo
 */
public class ChamadoArquivoRepository implements IPersistencia<ChamadoSuporte> {

    private static final String SEPARADOR = ";";
    private static final String CABECALHO = "id;titulo;descricao;prioridade;dataAbertura;status;idAtivo";

    private final Path arquivo;
    private final IPersistencia<AtivoTI> repositorioAtivos;

    public ChamadoArquivoRepository(String caminhoArquivo, IPersistencia<AtivoTI> repositorioAtivos) {
        this.arquivo = Paths.get(caminhoArquivo);
        this.repositorioAtivos = repositorioAtivos;
    }

    @Override
    public ChamadoSuporte salvar(ChamadoSuporte chamado) throws PersistenciaException {
        List<ChamadoSuporte> todos = this.listarTodos();
        int proximoId = 1;
        for (ChamadoSuporte existente : todos) {
            if (existente.getId() >= proximoId) {
                proximoId = existente.getId() + 1;
            }
        }
        chamado.setId(proximoId);
        todos.add(chamado);
        this.gravarTodos(todos);
        return chamado;
    }

    @Override
    public Optional<ChamadoSuporte> buscarPorId(int id) throws PersistenciaException {
        for (ChamadoSuporte chamado : this.listarTodos()) {
            if (chamado.getId() == id) {
                return Optional.of(chamado);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<ChamadoSuporte> listarTodos() throws PersistenciaException {
        List<ChamadoSuporte> chamados = new ArrayList<>();
        if (!Files.exists(this.arquivo)) {
            return chamados;
        }
        // Mapa id -> ativo para resolver as referências em uma única leitura
        Map<Integer, AtivoTI> ativosPorId = new HashMap<>();
        for (AtivoTI ativo : this.repositorioAtivos.listarTodos()) {
            ativosPorId.put(ativo.getId(), ativo);
        }
        int numeroLinha = 0;
        try (BufferedReader leitor = Files.newBufferedReader(this.arquivo, StandardCharsets.UTF_8)) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                if (numeroLinha == 1 || linha.trim().isEmpty()) {
                    continue;
                }
                String[] c = linha.split(SEPARADOR, -1);
                if (c.length != 7) {
                    throw new IllegalArgumentException("esperadas 7 colunas, encontradas " + c.length);
                }
                AtivoTI ativo = ativosPorId.get(Integer.parseInt(c[6]));
                if (ativo == null) {
                    throw new IllegalArgumentException("ativo de ID " + c[6] + " não existe");
                }
                chamados.add(new ChamadoSuporte(Integer.parseInt(c[0]), c[1], c[2], c[3],
                        LocalDate.parse(c[4]), c[5], ativo));
            }
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao ler o arquivo " + this.arquivo + ".", e);
        } catch (RuntimeException e) {
            throw new PersistenciaException("Linha " + numeroLinha + " do arquivo "
                    + this.arquivo + " está corrompida: " + e.getMessage(), e);
        }
        return chamados;
    }

    @Override
    public boolean atualizar(ChamadoSuporte chamado) throws PersistenciaException {
        List<ChamadoSuporte> todos = this.listarTodos();
        for (int i = 0; i < todos.size(); i++) {
            if (todos.get(i).getId() == chamado.getId()) {
                todos.set(i, chamado);
                this.gravarTodos(todos);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean remover(int id) throws PersistenciaException {
        List<ChamadoSuporte> todos = this.listarTodos();
        boolean removido = todos.removeIf(chamado -> chamado.getId() == id);
        if (removido) {
            this.gravarTodos(todos);
        }
        return removido;
    }

    public void gravarTodos(List<ChamadoSuporte> chamados) throws PersistenciaException {
        try {
            if (this.arquivo.getParent() != null) {
                Files.createDirectories(this.arquivo.getParent());
            }
            try (BufferedWriter escritor = Files.newBufferedWriter(this.arquivo, StandardCharsets.UTF_8)) {
                escritor.write(CABECALHO);
                escritor.newLine();
                for (ChamadoSuporte c : chamados) {
                    escritor.write(String.join(SEPARADOR,
                            String.valueOf(c.getId()), limpar(c.getTitulo()), limpar(c.getDescricao()),
                            c.getPrioridade(), c.getDataAbertura().toString(), c.getStatus(),
                            String.valueOf(c.getAtivoRelacionado().getId())));
                    escritor.newLine();
                }
            }
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao gravar o arquivo " + this.arquivo + ".", e);
        }
    }

    private static String limpar(String texto) {
        return texto == null ? "" : texto.replace(SEPARADOR, ",").replace("\n", " ").replace("\r", " ");
    }
}
