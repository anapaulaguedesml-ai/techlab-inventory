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
import java.util.List;
import java.util.Optional;

import techlab.exception.PersistenciaException;
import techlab.interfaces.IPersistencia;
import techlab.model.AtivoTI;
import techlab.model.DispositivoRede;
import techlab.model.EstacaoTrabalho;
import techlab.model.Servidor;
import techlab.persistence.AtivoFactory;

/**
 * Persistência de ativos em arquivo local .csv (separador ";").
 * Primeira etapa da persistência incremental do projeto.
 *
 * Formato de cada linha:
 * id;tipo;patrimonio;modelo;dataAquisicao;status;processador;ram;so;usuario;departamento;tipoDispositivo;portas
 */
public class AtivoArquivoRepository implements IPersistencia<AtivoTI> {

    private static final String SEPARADOR = ";";
    private static final String CABECALHO = "id;tipo;patrimonio;modelo;dataAquisicao;status;"
            + "processador;quantidadeRAM;sistemaOperacional;usuarioAlocado;departamento;"
            + "tipoDispositivo;quantidadePortas";

    private final Path arquivo;

    public AtivoArquivoRepository(String caminhoArquivo) {
        this.arquivo = Paths.get(caminhoArquivo);
    }

    @Override
    public AtivoTI salvar(AtivoTI ativo) throws PersistenciaException {
        List<AtivoTI> todos = this.listarTodos();
        int proximoId = 1;
        for (AtivoTI existente : todos) {
            if (existente.getId() >= proximoId) {
                proximoId = existente.getId() + 1;
            }
        }
        ativo.setId(proximoId);
        todos.add(ativo);
        this.gravarTodos(todos);
        return ativo;
    }

    @Override
    public Optional<AtivoTI> buscarPorId(int id) throws PersistenciaException {
        for (AtivoTI ativo : this.listarTodos()) {
            if (ativo.getId() == id) {
                return Optional.of(ativo);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<AtivoTI> listarTodos() throws PersistenciaException {
        List<AtivoTI> ativos = new ArrayList<>();
        if (!Files.exists(this.arquivo)) {
            return ativos;
        }
        int numeroLinha = 0;
        try (BufferedReader leitor = Files.newBufferedReader(this.arquivo, StandardCharsets.UTF_8)) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                if (numeroLinha == 1 || linha.trim().isEmpty()) {
                    continue; // pula o cabeçalho e linhas vazias
                }
                ativos.add(this.converterLinha(linha));
            }
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao ler o arquivo " + this.arquivo + ".", e);
        } catch (RuntimeException e) {
            throw new PersistenciaException("Linha " + numeroLinha + " do arquivo "
                    + this.arquivo + " está corrompida: " + e.getMessage(), e);
        }
        return ativos;
    }

    @Override
    public boolean atualizar(AtivoTI ativo) throws PersistenciaException {
        List<AtivoTI> todos = this.listarTodos();
        for (int i = 0; i < todos.size(); i++) {
            if (todos.get(i).getId() == ativo.getId()) {
                todos.set(i, ativo);
                this.gravarTodos(todos);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean remover(int id) throws PersistenciaException {
        List<AtivoTI> todos = this.listarTodos();
        boolean removido = todos.removeIf(ativo -> ativo.getId() == id);
        if (removido) {
            this.gravarTodos(todos);
        }
        return removido;
    }

    /** Sobrescreve o arquivo com a lista completa (usado também para exportar backup). */
    public void gravarTodos(List<AtivoTI> ativos) throws PersistenciaException {
        try {
            if (this.arquivo.getParent() != null) {
                Files.createDirectories(this.arquivo.getParent());
            }
            try (BufferedWriter escritor = Files.newBufferedWriter(this.arquivo, StandardCharsets.UTF_8)) {
                escritor.write(CABECALHO);
                escritor.newLine();
                for (AtivoTI ativo : ativos) {
                    escritor.write(this.converterAtivo(ativo));
                    escritor.newLine();
                }
            }
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao gravar o arquivo " + this.arquivo + ".", e);
        }
    }

    // ===================== Conversões linha <-> objeto =====================

    private String converterAtivo(AtivoTI ativo) {
        String processador = "", so = "", usuario = "", depto = "", tipoDisp = "";
        int ram = 0, portas = 0;
        if (ativo instanceof Servidor) {
            Servidor s = (Servidor) ativo;
            processador = s.getProcessador();
            ram = s.getQuantidadeRAM();
            so = s.getSistemaOperacional();
        } else if (ativo instanceof EstacaoTrabalho) {
            EstacaoTrabalho e = (EstacaoTrabalho) ativo;
            usuario = e.getUsuarioAlocado();
            depto = e.getDepartamento();
        } else if (ativo instanceof DispositivoRede) {
            DispositivoRede d = (DispositivoRede) ativo;
            tipoDisp = d.getTipoDispositivo();
            portas = d.getQuantidadePortas();
        }
        return String.join(SEPARADOR,
                String.valueOf(ativo.getId()), ativo.getTipo(), limpar(ativo.getCodigoPatrimonio()),
                limpar(ativo.getModelo()), ativo.getDataAquisicao().toString(), ativo.getStatus(),
                limpar(processador), String.valueOf(ram), limpar(so),
                limpar(usuario), limpar(depto), limpar(tipoDisp), String.valueOf(portas));
    }

    private AtivoTI converterLinha(String linha) {
        String[] c = linha.split(SEPARADOR, -1);
        if (c.length != 13) {
            throw new IllegalArgumentException("esperadas 13 colunas, encontradas " + c.length);
        }
        return AtivoFactory.criar(Integer.parseInt(c[0]), c[1], c[2], c[3], LocalDate.parse(c[4]), c[5],
                c[6], Integer.parseInt(c[7]), c[8], c[9], c[10], c[11], Integer.parseInt(c[12]));
    }

    /** Impede que o separador quebre as colunas do arquivo. */
    private static String limpar(String texto) {
        return texto == null ? "" : texto.replace(SEPARADOR, ",").replace("\n", " ").replace("\r", " ");
    }
}
