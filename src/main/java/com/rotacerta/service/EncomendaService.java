package com.rotacerta.service;

import com.rotacerta.exception.EntregaNaoConfirmadaException;
import com.rotacerta.exception.EntregadorIndisponivelException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TurnoEntrega;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Controla encomendas, confirmacoes antecipadas, reagendamentos, despacho e indicadores
public class EncomendaService {

    // Agrupa as entregas abertas de uma mesma loja para entregadores autonomos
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

    // Guarda os numeros do painel de economia da loja
    public static class ResumoEconomia {
        public int totalPedidos, aguardando, confirmadas, reagendadas, emRota, entregues;
        public int viagensEvitadas, tentativasFrustradas;
        public double kmEvitados, economiaEstimadaReais, taxaSucessoPercentual;
    }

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

    public Encomenda cadastrarEncomenda(String nome, String codigoEntrega, String empresaId,
                                        String clienteId, LocalDate dataPrevista, TurnoEntrega turno) {
        String id = "ENC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codigoFinal = (codigoEntrega == null || codigoEntrega.isBlank())
                ? Encomenda.gerarCodigoPadrao()
                : codigoEntrega.trim().toUpperCase();

        Encomenda nova = new Encomenda(
                id, nome, codigoFinal, empresaId, clienteId, null,
                dataPrevista, turno, StatusEntrega.AGUARDANDO_CONFIRMACAO,
                "", false, 0, 0, new ArrayList<>());
        nova.registrarEvento("Pedido cadastrado para " + nova.getAgendamentoResumo() + " (aguardando confirmação)");

        encomendas.add(nova);
        salvar();
        return nova;
    }

    // Cliente confirma presenca e opcionalmente deixa observacao para o entregador
    public void confirmarPresencaCliente(String encomendaId, String observacao) {
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO
                || enc.getStatus() == StatusEntrega.REAGENDADA
                || enc.getStatus() == StatusEntrega.TENTATIVA_FRUSTRADA) {
            if (observacao != null && !observacao.isBlank()) {
                enc.setObservacaoRecebimento(observacao);
            }
            enc.setStatus(StatusEntrega.CONFIRMADA);
            String extra = enc.getObservacaoRecebimento().isBlank()
                    ? ""
                    : " (Obs: " + enc.getObservacaoRecebimento() + ")";
            enc.registrarEvento("Cliente confirmou presença para " + enc.getAgendamentoResumo() + extra);
            salvar();
        }
    }

    // Cliente avisa que nao estara disponivel e escolhe nova data/turno, evitando viagem perdida
    public void reagendarPeloCliente(String encomendaId, LocalDate novaData, TurnoEntrega novoTurno, String motivo) {
        if (novaData == null || novoTurno == null) {
            throw new IllegalArgumentException("Informe a nova data e o novo turno para reagendar.");
        }
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() == StatusEntrega.EM_ROTA || enc.getStatus() == StatusEntrega.ENTREGUE) {
            throw new IllegalStateException("Nao e possivel reagendar uma entrega que ja esta em rota ou entregue.");
        }

        String anterior = enc.getAgendamentoResumo();
        enc.setDataPrevista(novaData);
        enc.setTurno(novoTurno);
        if (motivo != null && !motivo.isBlank()) {
            enc.setObservacaoRecebimento(motivo);
        }
        enc.setStatus(StatusEntrega.REAGENDADA);
        enc.setPublicadaNoRotaCerta(false);
        enc.incrementarViagensEvitadas();

        String motivoTxt = (motivo == null || motivo.isBlank()) ? "" : " - Motivo: " + motivo.trim();
        enc.registrarEvento("Cliente avisou ausência (" + anterior + ") e reagendou para "
                + enc.getAgendamentoResumo() + motivoTxt + " [viagem desnecessária evitada]");
        salvar();
    }

    // Empresa aprova a nova data/turno escolhida pelo cliente, liberando o pedido para expedicao
    public void aprovarReagendamento(String encomendaId) {
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() == StatusEntrega.REAGENDADA) {
            enc.setStatus(StatusEntrega.CONFIRMADA);
            enc.registrarEvento("Empresa aceitou o reagendamento para " + enc.getAgendamentoResumo() + " (pronta para sair)");
            salvar();
        }
    }

    // So permite despachar encomendas com presenca CONFIRMADA pelo destinatario
    public int despacharParaEntregador(List<Encomenda> alvos, Entregador entregador)
            throws EntregaNaoConfirmadaException, EntregadorIndisponivelException {
        if (alvos == null || alvos.isEmpty()) {
            throw new IllegalArgumentException("Selecione pelo menos uma encomenda para despachar.");
        }
        if (entregador == null) {
            throw new EntregadorIndisponivelException("Selecione um entregador para receber as entregas.");
        }
        if (!entregador.isDisponivel()) {
            throw new EntregadorIndisponivelException(entregador.getNome() + " está marcado como Indisponível.");
        }

        ArrayList<Encomenda> gerenciadas = new ArrayList<>();
        for (Encomenda item : alvos) {
            Encomenda real = buscarPorIdObrigatoria(item.getId());
            if (real.getStatus() != StatusEntrega.CONFIRMADA) {
                throw new EntregaNaoConfirmadaException(
                        "A encomenda " + real.getCodigoEntrega() + " (" + real.getNome()
                                + ") ainda está como '" + real.getStatus().getDescricao()
                                + "'. Só é permitido despachar entregas com presença CONFIRMADA pelo destinatário!");
            }
            if (real.getEntregadorId() != null) {
                throw new IllegalStateException("A encomenda " + real.getCodigoEntrega() + " já está atribuída.");
            }
            gerenciadas.add(real);
        }

        int jaEmRota = contarEmRotaPorEntregador(entregador.getId());
        if (jaEmRota + gerenciadas.size() > entregador.getCapacidadeMaxima()) {
            throw new EntregadorIndisponivelException(
                    entregador.getNome() + " já possui " + jaEmRota + " entrega(s) em rota e capacidade máxima de "
                            + entregador.getCapacidadeMaxima() + ". Selecione menos itens ou publique para autônomos.");
        }

        for (Encomenda enc : gerenciadas) {
            enc.setEntregadorId(entregador.getId());
            enc.setStatus(StatusEntrega.EM_ROTA);
            enc.setPublicadaNoRotaCerta(false);
            enc.registrarEvento("Despachada para o entregador " + entregador.getNome());
        }
        salvar();
        return gerenciadas.size();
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

    // Publica entregas confirmadas para entregadores autonomos (sem vinculo com a loja)
    public int publicarNoRotaCerta(List<Encomenda> alvos) throws EntregaNaoConfirmadaException {
        if (alvos == null || alvos.isEmpty()) {
            return 0;
        }
        ArrayList<Encomenda> validadas = new ArrayList<>();
        for (Encomenda enc : alvos) {
            Encomenda real = buscarPorIdObrigatoria(enc.getId());
            if (real.getStatus() != StatusEntrega.CONFIRMADA) {
                throw new EntregaNaoConfirmadaException(
                        "A encomenda " + real.getCodigoEntrega()
                                + " ainda não foi confirmada pelo cliente. Confirme antes de publicar no Rota Certa.");
            }
            if (real.getEntregadorId() == null && !real.isPublicadaNoRotaCerta()) {
                validadas.add(real);
            }
        }

        ArrayList<String> empresasAtualizadas = new ArrayList<>();
        for (Encomenda enc : validadas) {
            enc.setPublicadaNoRotaCerta(true);
            enc.registrarEvento("Publicada no mural Rota Certa para entregadores autônomos");
            if (!empresasAtualizadas.contains(enc.getEmpresaId())) {
                empresasAtualizadas.add(enc.getEmpresaId());
            }
        }

        for (int i = recusasOferta.size() - 1; i >= 0; i--) {
            if (empresasAtualizadas.contains(recusasOferta.get(i).empresaId)) {
                recusasOferta.remove(i);
            }
        }

        if (!validadas.isEmpty()) {
            salvar();
        }
        return validadas.size();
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
        ArrayList<OfertaLoja> todas = listarEntregasPublicadasPorEmpresa();
        ArrayList<OfertaLoja> visiveis = new ArrayList<>();

        for (OfertaLoja oferta : todas) {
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
            throw new EntregadorIndisponivelException("Você precisa estar Disponível para aceitar entregas.");
        }
        if (entregador.isVinculadoAEmpresa(empresaId)) {
            throw new EntregadorIndisponivelException("Você já faz parte da frota fixa desta loja.");
        }

        int jaEmRota = contarEmRotaPorEntregador(entregador.getId());
        int limite = Math.max(0, entregador.getCapacidadeMaxima() - jaEmRota);
        if (limite == 0) {
            throw new EntregadorIndisponivelException("Capacidade máxima atingida ("
                    + entregador.getCapacidadeMaxima() + " entregas em rota).");
        }

        int aceitas = 0;
        for (Encomenda candidata : loteOferta) {
            if (aceitas >= limite) {
                break;
            }
            Encomenda real = buscarPorIdObrigatoria(candidata.getId());
            if (real.getEmpresaId().equals(empresaId)
                    && real.getStatus() == StatusEntrega.CONFIRMADA
                    && real.getEntregadorId() == null
                    && real.isPublicadaNoRotaCerta()) {
                real.setEntregadorId(entregador.getId());
                real.setStatus(StatusEntrega.EM_ROTA);
                real.setPublicadaNoRotaCerta(false);
                real.registrarEvento("Entrega aceita no Rota Certa pelo autônomo " + entregador.getNome());
                aceitas++;
            }
        }

        if (aceitas > 0) {
            salvar();
        }
        return aceitas;
    }

    public boolean validarEConcluirEntrega(String encomendaId, String codigoInformado, String nomeEntregador) {
        if (codigoInformado == null || codigoInformado.isBlank()) {
            return false;
        }
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() != StatusEntrega.EM_ROTA) {
            return false;
        }
        if (enc.getCodigoEntrega().equalsIgnoreCase(codigoInformado.trim())) {
            enc.setStatus(StatusEntrega.ENTREGUE);
            enc.registrarEvento("Entrega concluída com código validado por " + nomeEntregador);
            salvar();
            return true;
        }
        return false;
    }

    // Se o entregador chegar no local e mesmo assim nao houver ninguem, registra tentativa frustrada
    public void registrarTentativaFrustrada(String encomendaId, String nomeEntregador, String motivo) {
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() != StatusEntrega.EM_ROTA) {
            throw new IllegalStateException("Só é possível registrar ausência em entregas que estejam Em Rota.");
        }
        enc.incrementarTentativasFrustradas();
        enc.setEntregadorId(null);
        enc.setPublicadaNoRotaCerta(false);
        enc.setStatus(StatusEntrega.TENTATIVA_FRUSTRADA);
        String detalhe = (motivo == null || motivo.isBlank()) ? "Destinatário ausente" : motivo.trim();
        enc.registrarEvento("Tentativa frustrada registrada por " + nomeEntregador + ": " + detalhe);
        salvar();
    }

    public void removerEncomendaSePendente(String encomendaId) {
        Encomenda enc = buscarPorIdObrigatoria(encomendaId);
        if (enc.getStatus() == StatusEntrega.EM_ROTA || enc.getStatus() == StatusEntrega.ENTREGUE) {
            throw new IllegalStateException("Não é possível excluir encomenda em rota ou já entregue.");
        }
        encomendas.remove(enc);
        salvar();
    }

    // Calcula os indicadores de economia e eficiencia logistica da empresa
    public ResumoEconomia calcularResumoEmpresa(String empresaId, double custoMedioPorViagem, List<Cliente> todosClientes) {
        ResumoEconomia res = new ResumoEconomia();
        ArrayList<Encomenda> lista = listarPorEmpresa(empresaId);
        res.totalPedidos = lista.size();

        for (Encomenda enc : lista) {
            if (enc.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO) {
                res.aguardando++;
            } else if (enc.getStatus() == StatusEntrega.CONFIRMADA) {
                res.confirmadas++;
            } else if (enc.getStatus() == StatusEntrega.REAGENDADA) {
                res.reagendadas++;
            } else if (enc.getStatus() == StatusEntrega.EM_ROTA) {
                res.emRota++;
            } else if (enc.getStatus() == StatusEntrega.ENTREGUE) {
                res.entregues++;
            }

            res.viagensEvitadas += enc.getViagensEvitadas();
            res.tentativasFrustradas += enc.getTentativasFrustradas();

            if (enc.getViagensEvitadas() > 0) {
                Cliente cli = buscarClienteNaLista(todosClientes, enc.getClienteId());
                double distIdaVolta = cli != null ? cli.getBairro().getDistanciaMediaKm() * 2.0 : 6.0;
                res.kmEvitados += enc.getViagensEvitadas() * distIdaVolta;
            }
        }

        res.economiaEstimadaReais = res.viagensEvitadas * Math.max(0.0, custoMedioPorViagem);
        int totalTentativasReais = res.entregues + res.tentativasFrustradas;
        res.taxaSucessoPercentual = totalTentativasReais == 0
                ? 100.0
                : ((double) res.entregues / totalTentativasReais) * 100.0;
        return res;
    }

    private Cliente buscarClienteNaLista(List<Cliente> clientes, String clienteId) {
        if (clientes == null || clienteId == null) {
            return null;
        }
        for (Cliente c : clientes) {
            if (c.getId().equals(clienteId)) {
                return c;
            }
        }
        return null;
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
