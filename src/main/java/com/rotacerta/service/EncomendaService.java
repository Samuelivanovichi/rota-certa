package com.rotacerta.service;

import com.rotacerta.exception.EntregadorIndisponivelException;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Controle das encomendas, confirmacoes e entregas publicadas no Rota Certa
public class EncomendaService {

    // Agrupa as entregas abertas de uma mesma loja
    public static class OfertaLoja {
        private String empresaId;
        private ArrayList<Encomenda> encomendas = new ArrayList<>();

        public OfertaLoja(String empresaId) {
            this.empresaId = empresaId;
        }

        public String getEmpresaId() {
            return empresaId;
        }

        public ArrayList<Encomenda> getEncomendas() {
            return encomendas;
        }
    }

    // Guarda qual entregador recusou qual loja para nao aparecer de novo ate nova publicacao
    private static class RecusaEntregador {
        String entregadorId;
        String empresaId;

        RecusaEntregador(String entregadorId, String empresaId) {
            this.entregadorId = entregadorId;
            this.empresaId = empresaId;
        }
    }

    private PersistenciaCsvService persistencia;
    private ArrayList<Encomenda> encomendas = new ArrayList<>();
    private ArrayList<RecusaEntregador> recusasOferta = new ArrayList<>();

    public EncomendaService(PersistenciaCsvService persistencia) {
        if (persistencia == null) {
            throw new IllegalArgumentException("PersistenciaCsvService obrigatorio.");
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
                id, nome, codigoFinal, empresaId, clienteId, null, StatusEntrega.AGUARDANDO_CONFIRMACAO, false);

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
        ArrayList<String> empresasAtualizadas = new ArrayList<>();

        for (Encomenda enc : alvos) {
            Encomenda gerenciada = buscarPorIdObrigatoria(enc.getId());
            if (gerenciada.getStatus() == StatusEntrega.CONFIRMADA
                    && gerenciada.getEntregadorId() == null
                    && !gerenciada.isPublicadaNoRotaCerta()) {
                gerenciada.setPublicadaNoRotaCerta(true);
                if (!empresasAtualizadas.contains(gerenciada.getEmpresaId())) {
                    empresasAtualizadas.add(gerenciada.getEmpresaId());
                }
                publicadas++;
            }
        }

        // Limpa recusas antigas da loja quando novas entregas sao publicadas
        for (int i = recusasOferta.size() - 1; i >= 0; i--) {
            if (empresasAtualizadas.contains(recusasOferta.get(i).empresaId)) {
                recusasOferta.remove(i);
            }
        }

        if (publicadas > 0) {
            salvar();
        }
        return publicadas;
    }

    public ArrayList<OfertaLoja> listarEntregasPublicadasPorEmpresa() {
        ArrayList<OfertaLoja> ofertas = new ArrayList<>();
        for (Encomenda enc : encomendas) {
            if (enc.getStatus() == StatusEntrega.CONFIRMADA
                    && enc.getEntregadorId() == null
                    && enc.isPublicadaNoRotaCerta()) {
                OfertaLoja ofertaExistente = null;
                for (OfertaLoja of : ofertas) {
                    if (of.getEmpresaId().equals(enc.getEmpresaId())) {
                        ofertaExistente = of;
                        break;
                    }
                }
                if (ofertaExistente == null) {
                    ofertaExistente = new OfertaLoja(enc.getEmpresaId());
                    ofertas.add(ofertaExistente);
                }
                ofertaExistente.getEncomendas().add(enc);
            }
        }
        return ofertas;
    }

    public ArrayList<OfertaLoja> listarEntregasPublicadasParaEntregador(Entregador entregador) {
        ArrayList<OfertaLoja> todasOfertas = listarEntregasPublicadasPorEmpresa();
        ArrayList<OfertaLoja> visiveis = new ArrayList<>();

        for (OfertaLoja oferta : todasOfertas) {
            String empresaId = oferta.getEmpresaId();
            if (entregador.isVinculadoAEmpresa(empresaId) || entregadorRecusouLoja(entregador.getId(), empresaId)) {
                continue;
            }
            visiveis.add(oferta);
        }
        return visiveis;
    }

    private boolean entregadorRecusouLoja(String entregadorId, String empresaId) {
        for (RecusaEntregador r : recusasOferta) {
            if (r.entregadorId.equals(entregadorId) && r.empresaId.equals(empresaId)) {
                return true;
            }
        }
        return false;
    }

    public void recusarEntregaPublicada(String entregadorId, String empresaId) {
        if (!entregadorRecusouLoja(entregadorId, empresaId)) {
            recusasOferta.add(new RecusaEntregador(entregadorId, empresaId));
        }
    }

    public int aceitarEntregaPublicada(String empresaId, Entregador entregador, List<Encomenda> loteOferta)
            throws EntregadorIndisponivelException {
        if (!entregador.isDisponivel()) {
            throw new EntregadorIndisponivelException("Voce precisa estar Disponivel para aceitar uma entrega.");
        }
        if (entregador.isVinculadoAEmpresa(empresaId)) {
            throw new EntregadorIndisponivelException("Voce ja faz parte da frota desta loja.");
        }

        int jaEmRota = contarEmRotaPorEntregador(entregador.getId());
        int limite = Math.max(0, entregador.getCapacidadeMaxima() - jaEmRota);
        if (limite == 0) {
            throw new EntregadorIndisponivelException("Capacidade maxima em rota atingida ("
                    + entregador.getCapacidadeMaxima() + " entregas). Conclua uma antes de pegar mais.");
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
            throw new IllegalStateException("Nao e possivel excluir encomenda em rota ou ja entregue.");
        }
        encomendas.remove(enc);
        salvar();
    }

    public void substituirTodas(List<Encomenda> novasEncomendas) {
        encomendas.clear();
        encomendas.addAll(novasEncomendas);
        recusasOferta.clear();
        salvar();
    }

    public ArrayList<Encomenda> listarTodas() {
        return new ArrayList<>(encomendas);
    }

    public ArrayList<Encomenda> listarPorEmpresa(String empresaId) {
        ArrayList<Encomenda> lista = new ArrayList<>();
        for (Encomenda e : encomendas) {
            if (e.getEmpresaId().equals(empresaId)) {
                lista.add(e);
            }
        }
        return lista;
    }

    public ArrayList<Encomenda> listarPorCliente(String clienteId) {
        ArrayList<Encomenda> lista = new ArrayList<>();
        for (Encomenda e : encomendas) {
            if (e.getClienteId().equals(clienteId)) {
                lista.add(e);
            }
        }
        return lista;
    }

    public ArrayList<Encomenda> listarPorEntregador(String entregadorId) {
        ArrayList<Encomenda> lista = new ArrayList<>();
        for (Encomenda e : encomendas) {
            if (entregadorId.equals(e.getEntregadorId())) {
                lista.add(e);
            }
        }
        return lista;
    }

    public Encomenda buscarPorId(String id) {
        for (Encomenda e : encomendas) {
            if (e.getId().equals(id)) {
                return e;
            }
        }
        return null;
    }

    private Encomenda buscarPorIdObrigatoria(String id) {
        Encomenda enc = buscarPorId(id);
        if (enc == null) {
            throw new IllegalArgumentException("Encomenda nao encontrada: " + id);
        }
        return enc;
    }
}
