package techlab;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

import techlab.dto.AtivoDTO;
import techlab.dto.ChamadoDTO;
import techlab.exception.ChamadoNaoEncontradoException;
import techlab.exception.EquipamentoNaoEncontradoException;
import techlab.exception.FalhaConexaoBDException;
import techlab.exception.PersistenciaException;
import techlab.exception.StatusAtivoInvalidoException;
import techlab.interfaces.IConexaoBD;
import techlab.interfaces.IPersistencia;
import techlab.model.AtivoTI;
import techlab.model.ChamadoSuporte;
import techlab.model.DispositivoRede;
import techlab.model.EstacaoTrabalho;
import techlab.model.Servidor;
import techlab.persistence.arquivo.AtivoArquivoRepository;
import techlab.persistence.arquivo.ChamadoArquivoRepository;
import techlab.persistence.banco.AtivoRepository;
import techlab.persistence.banco.ChamadoRepository;
import techlab.persistence.banco.ConexaoSQLite;
import techlab.service.AtivoService;
import techlab.service.ChamadoService;

/**
 * Camada de apresentação (CLI) do TechLab Inventory & Service Desk.
 *
 * Na inicialização tenta conectar ao SQLite. Se o banco não estiver disponível
 * (FalhaConexaoBDException), o sistema continua funcionando com persistência
 * em arquivos .csv — exemplo prático de resiliência.
 */
public class Main {

    private static final String CAMINHO_BANCO = "dados/techlab.db";
    private static final String CSV_ATIVOS = "dados/ativos.csv";
    private static final String CSV_CHAMADOS = "dados/chamados.csv";
    private static final String CSV_BACKUP_ATIVOS = "dados/backup_ativos.csv";
    private static final String CSV_BACKUP_CHAMADOS = "dados/backup_chamados.csv";

    private static final DateTimeFormatter FORMATO_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static Scanner scanner;
    private static AtivoService ativoService;
    private static ChamadoService chamadoService;
    private static IConexaoBD conexaoBD;
    private static String modoPersistencia;

    public static void main(String[] args) {
        scanner = new Scanner(System.in);
        inicializarPersistencia();
        popularDadosIniciais();

        int totalOperacoes = 0;
        boolean rodando = true;
        while (rodando) {
            try {
                exibirMenu();
                int opcao = lerInteiro("Escolha uma opção: ");
                switch (opcao) {
                    case 1: listarAtivos(); break;
                    case 2: cadastrarAtivo(); break;
                    case 3: buscarAtivo(); break;
                    case 4: filtrarAtivos(); break;
                    case 5: ordenarAtivos(); break;
                    case 6: atualizarStatusAtivo(); break;
                    case 7: removerAtivo(); break;
                    case 8: abrirChamado(); break;
                    case 9: listarChamados(); break;
                    case 10: fecharChamado(); break;
                    case 11: removerChamado(); break;
                    case 12: relatorioCustos(); break;
                    case 13: exportarBackupCsv(); break;
                    case 0: rodando = false; break;
                    default: System.out.println("Opção inválida.");
                }
            } catch (EquipamentoNaoEncontradoException | ChamadoNaoEncontradoException e) {
                System.out.println("Erro de negócio: " + e.getMessage());
            } catch (StatusAtivoInvalidoException e) {
                System.out.println("Status inválido: " + e.getMessage());
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Dados inválidos: " + e.getMessage());
            } catch (PersistenciaException e) {
                System.out.println("Falha de persistência: " + e.getMessage());
            } catch (NoSuchElementException e) {
                rodando = false; // entrada encerrada (Ctrl+Z / Ctrl+D)
            } catch (Exception e) {
                System.out.println("Erro inesperado: " + e.getMessage());
            } finally {
                totalOperacoes++;
            }
        }

        if (conexaoBD != null) {
            conexaoBD.desconectar();
        }
        scanner.close();
        System.out.println("\nTotal de interações nesta sessão: " + totalOperacoes);
        System.out.println("Sistema TechLab encerrado. Até logo!");
    }

    // ===================== Inicialização =====================

    private static void inicializarPersistencia() {
        IPersistencia<AtivoTI> repoAtivos;
        IPersistencia<ChamadoSuporte> repoChamados;
        try {
            ConexaoSQLite conexao = new ConexaoSQLite(CAMINHO_BANCO);
            conexao.conectar(); // lança FalhaConexaoBDException se não conseguir
            conexaoBD = conexao;
            repoAtivos = new AtivoRepository(conexao);
            repoChamados = new ChamadoRepository(conexao);
            modoPersistencia = "Banco de Dados SQLite (" + CAMINHO_BANCO + ")";
        } catch (FalhaConexaoBDException e) {
            System.out.println("AVISO: " + e.getMessage());
            System.out.println("AVISO: usando arquivos .csv como persistência alternativa.\n");
            AtivoArquivoRepository repoArquivo = new AtivoArquivoRepository(CSV_ATIVOS);
            repoAtivos = repoArquivo;
            repoChamados = new ChamadoArquivoRepository(CSV_CHAMADOS, repoArquivo);
            modoPersistencia = "Arquivos CSV (" + CSV_ATIVOS + ", " + CSV_CHAMADOS + ")";
        }
        ativoService = new AtivoService(repoAtivos);
        chamadoService = new ChamadoService(repoChamados, ativoService);
    }

    /** Na primeira execução (sem dados), cadastra alguns registros de exemplo. */
    private static void popularDadosIniciais() {
        try {
            if (!ativoService.listarTodos().isEmpty()) {
                return;
            }
            System.out.println("Primeira execução: cadastrando dados de exemplo...");
            ativoService.cadastrar(new Servidor(0, "SRV-001", "Dell PowerEdge R740",
                    LocalDate.of(2023, 5, 20), AtivoTI.STATUS_ATIVO, "Intel Xeon Gold", 128, "Ubuntu Server 24.04"));
            ativoService.cadastrar(new EstacaoTrabalho(0, "EST-050", "HP Z2 G9",
                    LocalDate.of(2024, 2, 15), AtivoTI.STATUS_ATIVO, "Ana Souza", "Engenharia"));
            ativoService.cadastrar(new DispositivoRede(0, "NET-010", "Cisco Catalyst 9200",
                    LocalDate.of(2021, 10, 3), AtivoTI.STATUS_ATIVO, "Switch", 48));
            ativoService.cadastrar(new EstacaoTrabalho(0, "EST-051", "Lenovo ThinkCentre M70",
                    LocalDate.of(2020, 8, 1), AtivoTI.STATUS_DESCARTADO, "Sem usuário", "Estoque"));
            chamadoService.abrirChamado(2, "Monitor piscando", "Monitor apresenta falhas intermitentes.",
                    ChamadoSuporte.PRIORIDADE_MEDIA);
            System.out.println();
        } catch (Exception e) {
            System.out.println("Aviso: não foi possível cadastrar dados de exemplo: " + e.getMessage());
        }
    }

    private static void exibirMenu() {
        System.out.println("\n================ TECHLAB INVENTORY & SERVICE DESK ================");
        System.out.println(" Persistência: " + modoPersistencia);
        System.out.println("------------------------------------------------------------------");
        System.out.println("  ATIVOS                          CHAMADOS");
        System.out.println("  1 - Listar ativos               8 - Abrir chamado");
        System.out.println("  2 - Cadastrar ativo             9 - Listar chamados");
        System.out.println("  3 - Buscar ativo (ID/patrim.)  10 - Fechar chamado");
        System.out.println("  4 - Filtrar ativos             11 - Remover chamado");
        System.out.println("  5 - Ordenar ativos");
        System.out.println("  6 - Atualizar status            RELATÓRIOS");
        System.out.println("  7 - Remover ativo              12 - Relatório de custos");
        System.out.println("                                 13 - Exportar backup .csv");
        System.out.println("  0 - Sair");
        System.out.println("==================================================================");
    }

    // ===================== Ativos =====================

    private static void listarAtivos() throws PersistenciaException {
        imprimirTabelaAtivos(ativoService.listarComoDTO());
    }

    private static void cadastrarAtivo() throws PersistenciaException {
        System.out.println("\nTipo de ativo: 1 - Servidor | 2 - Estação de Trabalho | 3 - Dispositivo de Rede");
        int tipo = lerInteiro("Tipo: ");
        if (tipo < 1 || tipo > 3) {
            throw new IllegalArgumentException("Tipo de ativo inválido.");
        }
        String patrimonio = lerTexto("Código de patrimônio: ");
        String modelo = lerTexto("Modelo: ");
        LocalDate data = lerData("Data de aquisição (dd/mm/aaaa): ");
        String status = escolherStatus();

        AtivoTI novo;
        if (tipo == 1) {
            String cpu = lerTexto("Processador: ");
            int ram = lerInteiro("Memória RAM (GB): ");
            String so = lerTexto("Sistema operacional: ");
            novo = new Servidor(0, patrimonio, modelo, data, status, cpu, ram, so);
        } else if (tipo == 2) {
            String usuario = lerTexto("Usuário alocado: ");
            String depto = lerTexto("Departamento: ");
            novo = new EstacaoTrabalho(0, patrimonio, modelo, data, status, usuario, depto);
        } else {
            String tipoDisp = lerTexto("Tipo do dispositivo (Switch, Roteador...): ");
            int portas = lerInteiro("Quantidade de portas: ");
            novo = new DispositivoRede(0, patrimonio, modelo, data, status, tipoDisp, portas);
        }
        AtivoTI salvo = ativoService.cadastrar(novo);
        System.out.println("Ativo cadastrado com sucesso! ID gerado: " + salvo.getId());
    }

    private static void buscarAtivo() throws PersistenciaException, EquipamentoNaoEncontradoException {
        String termo = lerTexto("Digite o ID ou o código de patrimônio: ");
        AtivoTI ativo;
        try {
            ativo = ativoService.buscarPorId(Integer.parseInt(termo));
        } catch (NumberFormatException e) {
            ativo = ativoService.buscarPorPatrimonio(termo);
        }
        System.out.println("\n" + ativo);
        System.out.printf("Custo de manutenção mensal: R$ %.2f | Em garantia: %s%n",
                ativo.calcularCustoManutencaoMensal(), ativo.possuiGarantia() ? "Sim" : "Não");
        if (ativo instanceof DispositivoRede) {
            ((DispositivoRede) ativo).testarPortas(); // casting para comportamento específico
        }
        List<ChamadoDTO> chamados = chamadoService.listarPorAtivo(ativo.getId());
        System.out.println("Chamados deste ativo: " + chamados.size());
        for (ChamadoDTO c : chamados) {
            System.out.println("  " + c);
        }
    }

    private static void filtrarAtivos() throws PersistenciaException {
        System.out.println("\nFiltrar por: 1 - Status | 2 - Tipo | 3 - Trecho do modelo");
        int opcao = lerInteiro("Opção: ");
        List<AtivoDTO> resultado;
        switch (opcao) {
            case 1:
                resultado = ativoService.filtrarPorStatus(escolherStatus());
                break;
            case 2:
                System.out.println("1 - Servidor | 2 - Estação Trabalho | 3 - Dispositivo Rede");
                int t = lerInteiro("Tipo: ");
                String tipo = t == 1 ? Servidor.TIPO : t == 2 ? EstacaoTrabalho.TIPO : DispositivoRede.TIPO;
                resultado = ativoService.filtrarPorTipo(tipo);
                break;
            case 3:
                resultado = ativoService.buscarPorModelo(lerTexto("Trecho do modelo: "));
                break;
            default:
                throw new IllegalArgumentException("Opção de filtro inválida.");
        }
        imprimirTabelaAtivos(resultado);
    }

    private static void ordenarAtivos() throws PersistenciaException {
        System.out.println("\nOrdenar por: 1 - Modelo (A-Z) | 2 - Custo (maior primeiro) | 3 - Data de aquisição");
        int opcao = lerInteiro("Opção: ");
        String criterio = opcao == 1 ? AtivoService.ORDENAR_MODELO
                : opcao == 2 ? AtivoService.ORDENAR_CUSTO
                : opcao == 3 ? AtivoService.ORDENAR_DATA : "";
        List<AtivoTI> ordenados = ativoService.listarOrdenado(criterio);
        System.out.println();
        for (AtivoTI ativo : ordenados) {
            System.out.println(ativo);
        }
    }

    private static void atualizarStatusAtivo() throws PersistenciaException, EquipamentoNaoEncontradoException {
        int id = lerInteiro("ID do ativo: ");
        System.out.println("Ativo atual: " + ativoService.buscarPorId(id).getStatus());
        ativoService.atualizarStatus(id, escolherStatus());
        System.out.println("Status atualizado com sucesso.");
    }

    private static void removerAtivo() throws PersistenciaException, EquipamentoNaoEncontradoException {
        int id = lerInteiro("ID do ativo a remover: ");
        AtivoTI ativo = ativoService.buscarPorId(id);
        if (!chamadoService.listarPorAtivo(id).isEmpty()) {
            throw new IllegalStateException("O ativo " + ativo.getCodigoPatrimonio()
                    + " possui chamados vinculados. Remova os chamados antes ou marque-o como Descartado.");
        }
        String confirma = lerTexto("Confirma a remoção de " + ativo.getCodigoPatrimonio() + "? (S/N): ");
        if (confirma.equalsIgnoreCase("S")) {
            ativoService.remover(id);
            System.out.println("Ativo removido.");
        } else {
            System.out.println("Remoção cancelada.");
        }
    }

    // ===================== Chamados =====================

    private static void abrirChamado() throws PersistenciaException, EquipamentoNaoEncontradoException {
        int idAtivo = lerInteiro("ID do ativo com problema: ");
        String titulo = lerTexto("Título: ");
        String descricao = lerTexto("Descrição: ");
        System.out.println("Prioridade: 1 - Baixa | 2 - Média | 3 - Alta");
        int p = lerInteiro("Prioridade: ");
        String prioridade = p == 1 ? ChamadoSuporte.PRIORIDADE_BAIXA
                : p == 2 ? ChamadoSuporte.PRIORIDADE_MEDIA
                : p == 3 ? ChamadoSuporte.PRIORIDADE_ALTA : "";
        ChamadoSuporte chamado = chamadoService.abrirChamado(idAtivo, titulo, descricao, prioridade);
        System.out.println("Chamado registrado com o número #" + chamado.getId() + ".");
    }

    private static void listarChamados() throws PersistenciaException {
        List<ChamadoDTO> chamados = chamadoService.listarPorPrioridade();
        System.out.println();
        if (chamados.isEmpty()) {
            System.out.println("Nenhum chamado registrado.");
            return;
        }
        System.out.println(ChamadoDTO.cabecalho());
        for (ChamadoDTO c : chamados) {
            System.out.println(c);
        }
    }

    private static void fecharChamado() throws PersistenciaException, ChamadoNaoEncontradoException {
        chamadoService.fecharChamado(lerInteiro("Número do chamado: "));
    }

    private static void removerChamado() throws PersistenciaException, ChamadoNaoEncontradoException {
        int id = lerInteiro("Número do chamado a remover: ");
        chamadoService.remover(id);
        System.out.println("Chamado #" + id + " removido.");
    }

    // ===================== Relatórios =====================

    private static void relatorioCustos() throws PersistenciaException {
        System.out.println("\n=== RELATÓRIO DE CUSTOS TECHLAB ===");
        System.out.println("\nQuantidade de ativos por tipo:");
        for (Map.Entry<String, Integer> item : ativoService.contarPorTipo().entrySet()) {
            System.out.printf("  %-18s %d%n", item.getKey(), item.getValue());
        }
        System.out.println("\nCusto mensal por status:");
        for (Map.Entry<String, Double> item : ativoService.custoPorStatus().entrySet()) {
            System.out.printf("  %-18s R$ %10.2f%n", item.getKey(), item.getValue());
        }
        System.out.printf("%nCUSTO MENSAL TOTAL (sem descartados): R$ %.2f%n", ativoService.calcularCustoTotal());
    }

    /** Exporta todos os dados atuais para .csv, qualquer que seja a persistência em uso. */
    private static void exportarBackupCsv() throws PersistenciaException {
        List<AtivoTI> ativos = ativoService.listarTodos();
        AtivoArquivoRepository backupAtivos = new AtivoArquivoRepository(CSV_BACKUP_ATIVOS);
        backupAtivos.gravarTodos(ativos);
        new ChamadoArquivoRepository(CSV_BACKUP_CHAMADOS, backupAtivos).gravarTodos(chamadoService.listarTodos());
        System.out.println("Backup exportado: " + CSV_BACKUP_ATIVOS + " e " + CSV_BACKUP_CHAMADOS);
    }

    // ===================== Utilitários de entrada =====================

    private static void imprimirTabelaAtivos(List<AtivoDTO> ativos) {
        System.out.println();
        if (ativos.isEmpty()) {
            System.out.println("Nenhum ativo encontrado.");
            return;
        }
        System.out.println(AtivoDTO.cabecalho());
        for (AtivoDTO dto : ativos) {
            System.out.println(dto);
        }
        System.out.println("Total: " + ativos.size() + " ativo(s).");
    }

    private static String escolherStatus() {
        System.out.println("Status: 1 - Ativo | 2 - Em Manutenção | 3 - Descartado");
        int s = lerInteiro("Status: ");
        switch (s) {
            case 1: return AtivoTI.STATUS_ATIVO;
            case 2: return AtivoTI.STATUS_MANUTENCAO;
            case 3: return AtivoTI.STATUS_DESCARTADO;
            default: throw new StatusAtivoInvalidoException("Opção de status inválida.");
        }
    }

    /** Lê um número inteiro, repetindo a pergunta até a entrada ser válida. */
    private static int lerInteiro(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String linha = scanner.nextLine().trim();
            try {
                return Integer.parseInt(linha);
            } catch (NumberFormatException e) {
                System.out.println("Entrada inválida. Digite um número inteiro.");
            }
        }
    }

    private static String lerTexto(String mensagem) {
        while (true) {
            System.out.print(mensagem);
            String linha = scanner.nextLine().trim();
            if (!linha.isEmpty()) {
                return linha;
            }
            System.out.println("Este campo é obrigatório.");
        }
    }

    private static LocalDate lerData(String mensagem) {
        while (true) {
            String texto = lerTexto(mensagem);
            try {
                LocalDate data = LocalDate.parse(texto, FORMATO_BR);
                if (data.isAfter(LocalDate.now())) {
                    System.out.println("A data não pode estar no futuro.");
                    continue;
                }
                return data;
            } catch (DateTimeParseException e) {
                System.out.println("Data inválida. Use o formato dd/mm/aaaa (ex: 15/03/2024).");
            }
        }
    }
}
