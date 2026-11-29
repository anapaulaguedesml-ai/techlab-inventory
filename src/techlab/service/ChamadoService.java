package techlab.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import techlab.dto.ChamadoDTO;
import techlab.exception.ChamadoNaoEncontradoException;
import techlab.exception.EquipamentoNaoEncontradoException;
import techlab.exception.PersistenciaException;
import techlab.interfaces.IPersistencia;
import techlab.model.AtivoTI;
import techlab.model.ChamadoSuporte;

/**
 * Camada de serviço dos chamados de suporte.
 */
public class ChamadoService {

    private final IPersistencia<ChamadoSuporte> repositorio;
    private final AtivoService ativoService;

    public ChamadoService(IPersistencia<ChamadoSuporte> repositorio, AtivoService ativoService) {
        if (repositorio == null || ativoService == null) {
            throw new IllegalArgumentException("Repositório e serviço de ativos são obrigatórios.");
        }
        this.repositorio = repositorio;
        this.ativoService = ativoService;
    }

    /**
     * Abre um chamado para o ativo informado. Se a prioridade for Alta,
     * o ativo vai para "Em Manutenção" e essa mudança também é gravada.
     */
    public ChamadoSuporte abrirChamado(int idAtivo, String titulo, String descricao, String prioridade)
            throws EquipamentoNaoEncontradoException, PersistenciaException {
        AtivoTI ativo = this.ativoService.buscarPorId(idAtivo);
        ChamadoSuporte chamado = new ChamadoSuporte(titulo, descricao, prioridade, ativo);
        chamado.aplicarRegrasDeAbertura();
        this.ativoService.salvarAlteracoes(ativo);
        return this.repositorio.salvar(chamado);
    }

    public ChamadoSuporte buscarPorId(int id) throws ChamadoNaoEncontradoException, PersistenciaException {
        return this.repositorio.buscarPorId(id)
                .orElseThrow(() -> new ChamadoNaoEncontradoException("Chamado #" + id + " não encontrado."));
    }

    public void fecharChamado(int id) throws ChamadoNaoEncontradoException, PersistenciaException {
        ChamadoSuporte chamado = this.buscarPorId(id);
        chamado.fechar();
        this.repositorio.atualizar(chamado);
    }

    public void remover(int id) throws ChamadoNaoEncontradoException, PersistenciaException {
        if (!this.repositorio.remover(id)) {
            throw new ChamadoNaoEncontradoException("Chamado #" + id + " não encontrado.");
        }
    }

    /** Lista ordenada: abertos primeiro, depois por prioridade (Alta -> Baixa), depois por ID. */
    public List<ChamadoDTO> listarPorPrioridade() throws PersistenciaException {
        List<ChamadoSuporte> lista = new ArrayList<>(this.repositorio.listarTodos());
        lista.sort(Comparator
                .comparing((ChamadoSuporte c) -> ChamadoSuporte.STATUS_FECHADO.equals(c.getStatus()))
                .thenComparing(Comparator.comparingInt(ChamadoSuporte::getPesoPrioridade).reversed())
                .thenComparingInt(ChamadoSuporte::getId));
        List<ChamadoDTO> resultado = new ArrayList<>();
        for (ChamadoSuporte chamado : lista) {
            resultado.add(ChamadoDTO.de(chamado));
        }
        return resultado;
    }

    public List<ChamadoDTO> listarPorAtivo(int idAtivo) throws PersistenciaException {
        List<ChamadoDTO> resultado = new ArrayList<>();
        for (ChamadoSuporte chamado : this.repositorio.listarTodos()) {
            if (chamado.getAtivoRelacionado().getId() == idAtivo) {
                resultado.add(ChamadoDTO.de(chamado));
            }
        }
        return resultado;
    }

    public List<ChamadoSuporte> listarTodos() throws PersistenciaException {
        return this.repositorio.listarTodos();
    }
}
