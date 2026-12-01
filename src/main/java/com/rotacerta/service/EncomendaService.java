package com.rotacerta.service;

import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Gerencia as encomendas, confirmações de clientes, despacho para frota e mural do Rota Certa.
 */
public class EncomendaService {

    private final PersistenciaCsvService persistencia;
    private final List<Encomenda> encomendas = new ArrayList<>();
    private final Map<String, Set<String>> ofertasRecusadasPorEntregador = new HashMap<>();

    public EncomendaService(PersistenciaCsvService persistencia) {
        if (persistencia == null) {
            throw new IllegalArgumentException("PersistenciaCsvService obrigatório.");
        }
        this.persistencia = persistencia;
    }

    public void carregarDoDisco() {
        encomendas.clear();
        encomendas.addAll(persistencia.carregarEncomendas());
    }

    public void salvar() {
        persistencia.salvarEncomendas(encomendas);
    }

    public Encomenda cadastrarEncomenda(String nome, String codigoEntrega, String empresaId, String clienteId) {
        String id = "ENC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codigoFinal = (codigoEntrega == null || codigoEntrega.isBlank())
                ? Encomenda.gerarCodigoPadrao()
                : codigoEntrega.trim().toUpperCase();

        Encomenda nova = new Encomenda(
                id,
                nome,
                codigoFinal,
                empresaId,
                clienteId,
                null,
                StatusEntrega.AGUARDANDO_CONFIRMACAO,
                false);

        encomendas.add(nova);
        salvar();
        return nova;
    }

    public void confirmarPresencaCliente(String encomendaId) {
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO) {
            enc.setStatus(StatusEntrega.CONFIRMADA);
            salvar();
        }
    }

    public int despacharRotas(List<RotaEntregador> rotas) {
        int despachadas = 0;
        for (RotaEntregador rota : rotas) {
            String entregadorId = rota.getEntregador().getId();
            for (Encomenda encRota : rota.getEncomendasOrdenadas()) {
                Encomenda gerenciada = buscarPorIdObrigatoria(encRota.getId());
                gerenciada.setEntregadorId(entregadorId);
                gerenciada.setStatus(StatusEntrega.EM_ROTA);
                gerenciada.setPublicadaNoRotaCerta(false);
                despachadas++;
            }
        }
        if (despachadas > 0) {
            salvar();
        }
        return despachadas;
    }

    public void reatribuirRotasEmAndamento(List<RotaEntregador> novasRotas, List<Encomenda> excedentes) {
        int alteradas = 0;
        for (RotaEntregador rota : novasRotas) {
            String entregadorId = rota.getEntregador().getId();
            for (Encomenda encRota : rota.getEncomendasOrdenadas()) {
                Encomenda gerenciada = buscarPorIdObrigatoria(encRota.getId());
                if (gerenciada.getStatus() != StatusEntrega.ENTREGUE) {
                    gerenciada.setEntregadorId(entregadorId);
                    gerenciada.setStatus(StatusEntrega.EM_ROTA);
                    gerenciada.setPublicadaNoRotaCerta(false);
                    alteradas++;
                }
            }
        }
        for (Encomenda exc : excedentes) {
            Encomenda gerenciada = buscarPorIdObrigatoria(exc.getId());
            if (gerenciada.getStatus() != StatusEntrega.ENTREGUE) {
                gerenciada.setEntregadorId(null);
                gerenciada.setStatus(StatusEntrega.CONFIRMADA);
                gerenciada.setPublicadaNoRotaCerta(false);
                alteradas++;
            }
        }
        if (alteradas > 0) {
            salvar();
        }
    }

    public int contarEmRotaPorEntregador(String entregadorId) {
        if (entregadorId == null) {
            return 0;
        }
        int cont = 0;
        for (Encomenda enc : encomendas) {
            if (entregadorId.equals(enc.getEntregadorId()) && enc.getStatus() == StatusEntrega.EM_ROTA) {
                cont++;
            }
        }
        return cont;
    }

    public int publicarNoRotaCerta(List<Encomenda> alvos) {
        int publicadas = 0;
        Set<String> empresasAtualizadas = new HashSet<>();
        for (Encomenda enc : alvos) {
            Encomenda gerenciada = buscarPorIdObrigatoria(enc.getId());
            if (gerenciada.getStatus() == StatusEntrega.CONFIRMADA
                    && gerenciada.getEntregadorId() == null
                    && !gerenciada.isPublicadaNoRotaCerta()) {
                gerenciada.setPublicadaNoRotaCerta(true);
                empresasAtualizadas.add(gerenciada.getEmpresaId());
                publicadas++;
            }
        }
        for (Set<String> recusadas : ofertasRecusadasPorEntregador.values()) {
            recusadas.removeAll(empresasAtualizadas);
        }
        if (publicadas > 0) {
            salvar();
        }
        return publicadas;
    }

    public Map<String, List<Encomenda>> listarEntregasPublicadasPorEmpresa() {
        Map<String, List<Encomenda>> ofertas = new LinkedHashMap<>();
        for (Encomenda enc : encomendas) {
            if (enc.getStatus() == StatusEntrega.CONFIRMADA
                    && enc.getEntregadorId() == null
                    && enc.isPublicadaNoRotaCerta()) {
                String empId = enc.getEmpresaId();
                if (!ofertas.containsKey(empId)) {
                    ofertas.put(empId, new ArrayList<>());
                }
                ofertas.get(empId).add(enc);
            }
        }
        return ofertas;
    }

    public Map<String, List<Encomenda>> listarEntregasPublicadasParaEntregador(Entregador entregador) {
        Set<String> recusadas = ofertasRecusadasPorEntregador.get(entregador.getId());
        if (recusadas == null) {
            recusadas = new HashSet<>();
        }
        Map<String, List<Encomenda>> visiveis = new LinkedHashMap<>();

        for (Map.Entry<String, List<Encomenda>> entry : listarEntregasPublicadasPorEmpresa().entrySet()) {
            String empresaId = entry.getKey();
            if (entregador.isVinculadoAEmpresa(empresaId) || recusadas.contains(empresaId)) {
                continue;
            }
            visiveis.put(empresaId, entry.getValue());
        }
        return visiveis;
    }

    public void recusarEntregaPublicada(String entregadorId, String empresaId) {
        if (!ofertasRecusadasPorEntregador.containsKey(entregadorId)) {
            ofertasRecusadasPorEntregador.put(entregadorId, new HashSet<>());
        }
        ofertasRecusadasPorEntregador.get(entregadorId).add(empresaId);
    }

    public int aceitarEntregaPublicada(String empresaId, Entregador entregador, List<Encomenda> loteOferta) {
        if (!entregador.isDisponivel()) {
            throw new IllegalStateException("Você precisa estar Disponível para aceitar uma entrega.");
        }
        if (entregador.isVinculadoAEmpresa(empresaId)) {
            throw new IllegalStateException("Você já é da frota vinculada desta loja.");
        }

        int jaEmRota = contarEmRotaPorEntregador(entregador.getId());
        int limite = Math.max(0, entregador.getCapacidadeMaxima() - jaEmRota);
        if (limite == 0) {
            throw new IllegalStateException("Você já atingiu sua capacidade máxima em rota ("
                    + entregador.getCapacidadeMaxima() + " entregas). Conclua entregas antes de aceitar novas.");
        }

        int aceitas = 0;

        for (Encomenda candidata : loteOferta) {
            if (aceitas >= limite) {
                break;
            }
            Encomenda gerenciada = buscarPorIdObrigatoria(candidata.getId());
            if (gerenciada.getEmpresaId().equals(empresaId)
                    && gerenciada.getStatus() == StatusEntrega.CONFIRMADA
                    && gerenciada.getEntregadorId() == null
                    && gerenciada.isPublicadaNoRotaCerta()) {
                gerenciada.setEntregadorId(entregador.getId());
                gerenciada.setStatus(StatusEntrega.EM_ROTA);
                gerenciada.setPublicadaNoRotaCerta(false);
                aceitas++;
            }
        }

        if (aceitas > 0) {
            salvar();
        }
        return aceitas;
    }

    public boolean validarEConcluirEntrega(String encomendaId, String codigoInformado) {
        if (codigoInformado == null || codigoInformado.isBlank()) {
            return false;
        }
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() != StatusEntrega.EM_ROTA) {
            return false;
        }
        if (enc.getCodigoEntrega().equalsIgnoreCase(codigoInformado.trim())) {
            enc.setStatus(StatusEntrega.ENTREGUE);
            salvar();
            return true;
        }
        return false;
    }

    public void removerEncomendaSePendente(String encomendaId) {
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() == StatusEntrega.EM_ROTA || enc.getStatus() == StatusEntrega.ENTREGUE) {
            throw new IllegalStateException("Não é possível excluir uma encomenda em rota ou entregue.");
        }
        encomendas.remove(enc);
        salvar();
    }

    public void substituirTodas(List<Encomenda> novasEncomendas) {
        encomendas.clear();
        encomendas.addAll(novasEncomendas);
        ofertasRecusadasPorEntregador.clear();
        salvar();
    }

    public List<Encomenda> listarTodas() {
        return Collections.unmodifiableList(encomendas);
    }

    public List<Encomenda> listarPorEmpresa(String empresaId) {
        List<Encomenda> lista = new ArrayList<>();
        for (Encomenda e : encomendas) {
            if (e.getEmpresaId().equals(empresaId)) {
                lista.add(e);
            }
        }
        return lista;
    }

    public List<Encomenda> listarPorCliente(String clienteId) {
        List<Encomenda> lista = new ArrayList<>();
        for (Encomenda e : encomendas) {
            if (e.getClienteId().equals(clienteId)) {
                lista.add(e);
            }
        }
        return lista;
    }

    public List<Encomenda> listarPorEntregador(String entregadorId) {
        List<Encomenda> lista = new ArrayList<>();
        for (Encomenda e : encomendas) {
            if (entregadorId.equals(e.getEntregadorId())) {
                lista.add(e);
            }
        }
        return lista;
    }

    public Optional<Encomenda> buscarPorId(String id) {
        for (Encomenda e : encomendas) {
            if (e.getId().equals(id)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    private Encomenda buscarPorIdObrigatoria(String id) {
        return buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Encomenda não encontrada: " + id));
    }
}
