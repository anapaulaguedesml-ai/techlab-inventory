package techlab.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import techlab.dto.AtivoDTO;
import techlab.exception.EquipamentoNaoEncontradoException;
import techlab.exception.PersistenciaException;
import techlab.interfaces.IPersistencia;
import techlab.model.AtivoTI;

/**
 * Camada de serviço (regras de negócio) dos ativos.
 * Depende apenas do contrato IPersistencia, então funciona igual
 * com o repositório em arquivo CSV ou com o repositório SQLite.
 */
public class AtivoService {

    public static final String ORDENAR_MODELO = "modelo";
    public static final String ORDENAR_CUSTO = "custo";
    public static final String ORDENAR_DATA = "data";

    private final IPersistencia<AtivoTI> repositorio;

    public AtivoService(IPersistencia<AtivoTI> repositorio) {
        if (repositorio == null) {
            throw new IllegalArgumentException("Repositório de ativos é obrigatório.");
        }
        this.repositorio = repositorio;
    }

    // ===================== CRUD =====================

    /** Cadastra um ativo, impedindo patrimônio duplicado (usa equals). */
    public AtivoTI cadastrar(AtivoTI novo) throws PersistenciaException {
        for (AtivoTI existente : this.repositorio.listarTodos()) {
            if (existente.equals(novo)) {
                throw new IllegalArgumentException("Já existe um ativo com o patrimônio "
                        + novo.getCodigoPatrimonio() + ".");
            }
        }
        return this.repositorio.salvar(novo);
    }

    public AtivoTI buscarPorId(int id)
            throws EquipamentoNaoEncontradoException, PersistenciaException {
        return this.repositorio.buscarPorId(id)
                .orElseThrow(() -> new EquipamentoNaoEncontradoException(
                        "Equipamento com ID " + id + " não encontrado."));
    }

    public AtivoTI buscarPorPatrimonio(String codigo)
            throws EquipamentoNaoEncontradoException, PersistenciaException {
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            if (ativo.getCodigoPatrimonio().equalsIgnoreCase(codigo.trim())) {
                return ativo;
            }
        }
        throw new EquipamentoNaoEncontradoException("Equipamento com patrimônio " + codigo + " não encontrado.");
    }

    public List<AtivoTI> listarTodos() throws PersistenciaException {
        return this.repositorio.listarTodos();
    }

    public void atualizarStatus(int id, String novoStatus)
            throws EquipamentoNaoEncontradoException, PersistenciaException {
        AtivoTI ativo = this.buscarPorId(id);
        ativo.setStatus(novoStatus); // pode lançar StatusAtivoInvalidoException
        this.repositorio.atualizar(ativo);
    }

    /** Grava no repositório alterações feitas em um ativo já existente. */
    public void salvarAlteracoes(AtivoTI ativo)
            throws EquipamentoNaoEncontradoException, PersistenciaException {
        if (!this.repositorio.atualizar(ativo)) {
            throw new EquipamentoNaoEncontradoException(
                    "Equipamento com ID " + ativo.getId() + " não encontrado.");
        }
    }

    public void remover(int id) throws EquipamentoNaoEncontradoException, PersistenciaException {
        if (!this.repositorio.remover(id)) {
            throw new EquipamentoNaoEncontradoException("Equipamento com ID " + id + " não encontrado.");
        }
    }

    // ===================== Coleções: filtros, ordenação e agrupamento =====================

    public List<AtivoDTO> listarComoDTO() throws PersistenciaException {
        List<AtivoDTO> resultado = new ArrayList<>();
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            resultado.add(AtivoDTO.de(ativo));
        }
        return resultado;
    }

    public List<AtivoDTO> filtrarPorStatus(String status) throws PersistenciaException {
        List<AtivoDTO> resultado = new ArrayList<>();
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            if (ativo.getStatus().equalsIgnoreCase(status.trim())) {
                resultado.add(AtivoDTO.de(ativo));
            }
        }
        return resultado;
    }

    public List<AtivoDTO> filtrarPorTipo(String tipo) throws PersistenciaException {
        List<AtivoDTO> resultado = new ArrayList<>();
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            if (ativo.getTipo().equalsIgnoreCase(tipo.trim())) {
                resultado.add(AtivoDTO.de(ativo));
            }
        }
        return resultado;
    }

    /** Busca textual por trecho do modelo (sem diferenciar maiúsculas). */
    public List<AtivoDTO> buscarPorModelo(String trecho) throws PersistenciaException {
        String termo = trecho.trim().toLowerCase();
        List<AtivoDTO> resultado = new ArrayList<>();
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            if (ativo.getModelo().toLowerCase().contains(termo)) {
                resultado.add(AtivoDTO.de(ativo));
            }
        }
        return resultado;
    }

    /** Ordena por modelo (A-Z), custo (maior primeiro) ou data de aquisição (mais antigo primeiro). */
    public List<AtivoTI> listarOrdenado(String criterio) throws PersistenciaException {
        List<AtivoTI> lista = new ArrayList<>(this.repositorio.listarTodos());
        Comparator<AtivoTI> comparador;
        switch (criterio) {
            case ORDENAR_CUSTO:
                comparador = Comparator.comparingDouble(AtivoTI::calcularCustoManutencaoMensal).reversed();
                break;
            case ORDENAR_DATA:
                comparador = Comparator.comparing(AtivoTI::getDataAquisicao);
                break;
            case ORDENAR_MODELO:
                comparador = Comparator.comparing(AtivoTI::getModelo, String.CASE_INSENSITIVE_ORDER);
                break;
            default:
                throw new IllegalArgumentException("Critério de ordenação inválido: " + criterio);
        }
        lista.sort(comparador);
        return lista;
    }

    /** Mapa tipo -> quantidade de ativos (TreeMap mantém as chaves em ordem alfabética). */
    public Map<String, Integer> contarPorTipo() throws PersistenciaException {
        Map<String, Integer> contagem = new TreeMap<>();
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            contagem.merge(ativo.getTipo(), 1, Integer::sum);
        }
        return contagem;
    }

    /** Mapa status -> custo mensal somado. */
    public Map<String, Double> custoPorStatus() throws PersistenciaException {
        Map<String, Double> custos = new TreeMap<>();
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            custos.merge(ativo.getStatus(), ativo.calcularCustoManutencaoMensal(), Double::sum);
        }
        return custos;
    }

    /** Custo mensal total, desconsiderando ativos descartados. */
    public double calcularCustoTotal() throws PersistenciaException {
        double total = 0.0;
        for (AtivoTI ativo : this.repositorio.listarTodos()) {
            if (!ativo.isDescartado()) {
                total += ativo.calcularCustoManutencaoMensal();
            }
        }
        return total;
    }
}
