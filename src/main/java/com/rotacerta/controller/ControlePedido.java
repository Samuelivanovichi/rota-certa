package com.rotacerta.controller;

import com.rotacerta.model.Pedido;
import com.rotacerta.model.RepositorioPedido;
import com.rotacerta.model.StatusPedido;

import java.time.LocalDate;
import java.util.ArrayList;

// Controla cadastro, disponibilidade, reagendamento, validacao por codigo e tentativas
public class ControlePedido {
    private RepositorioPedido repo;
    private ArrayList<Pedido> listaPedidos;

    public ControlePedido() {
        this(new RepositorioPedido());
    }

    public ControlePedido(RepositorioPedido repo) {
        this.repo = repo;
        this.listaPedidos = repo.listarTodos();
    }

    public void salvar() { repo.salvarTodos(listaPedidos); }

    public void substituirTodos(ArrayList<Pedido> novos) {
        listaPedidos = new ArrayList<>(novos);
        salvar();
    }

    public ArrayList<Pedido> listarTodos() { return new ArrayList<>(listaPedidos); }

    public Pedido buscarPorId(String id) {
        for (Pedido p : listaPedidos) if (p.getId().equals(id)) return p;
        return null;
    }

    private Pedido exigir(String id) {
        Pedido p = buscarPorId(id);
        if (p == null) throw new PedidoInvalidoException("Pedido não encontrado.");
        return p;
    }

    public Pedido cadastrarPedido(String desc, String empId, String cliId, String entId,
                                  String endereco, LocalDate data, String horario, String nomeEmp) {
        if (desc == null || desc.isBlank()) throw new PedidoInvalidoException("Informe a descrição.");
        if (cliId == null || cliId.isBlank()) throw new PedidoInvalidoException("Selecione o cliente.");
        if (endereco == null || endereco.isBlank()) throw new PedidoInvalidoException("Informe o endereço.");
        if (data == null) throw new PedidoInvalidoException("Informe a data prevista.");

        String id = "PED-" + (listaPedidos.size() + 1);
        Pedido p = new Pedido(id, desc, Pedido.gerarCodigoConfirmacao(), empId, cliId, entId,
                endereco, LocalDate.now(), data, horario, StatusPedido.AGUARDANDO_CONFIRMACAO);
        p.registrarHistorico("Cadastrado por " + nomeEmp + " (código " + p.getCodigoConfirmacao() + ").");
        listaPedidos.add(p);
        salvar();
        return p;
    }

    public void marcarDisponivel(String id) {
        Pedido p = exigir(id);
        if (p.getStatus() == StatusPedido.ENTREGUE) throw new PedidoInvalidoException("Pedido já entregue.");
        p.setStatus(StatusPedido.CONFIRMADO);
        p.registrarHistorico("Cliente confirmou disponibilidade para " + p.getDataHorarioResumo() + ".");
        salvar();
    }

    public void marcarIndisponivel(String id, String motivo) {
        Pedido p = exigir(id);
        if (p.getStatus() == StatusPedido.ENTREGUE) throw new PedidoInvalidoException("Pedido já entregue.");
        p.setStatus(StatusPedido.INDISPONIVEL);
        p.setMotivoReagendamento(motivo);
        p.registrarHistorico("Cliente marcou indisponibilidade. " + (motivo == null ? "" : motivo));
        salvar();
    }

    public void marcarIndefinido(String id) {
        Pedido p = exigir(id);
        if (p.getStatus() == StatusPedido.ENTREGUE) throw new PedidoInvalidoException("Pedido já entregue.");
        p.setStatus(StatusPedido.PENDENTE);
        p.registrarHistorico("Cliente marcou que ainda não consegue confirmar (Pendente).");
        salvar();
    }

    public void solicitarReagendamento(String id, LocalDate novaData, String novoHorario, String motivo) {
        Pedido p = exigir(id);
        if (p.getStatus() == StatusPedido.ENTREGUE) throw new PedidoInvalidoException("Pedido já entregue.");
        if (novaData == null || novoHorario == null || novoHorario.isBlank()) {
            throw new PedidoInvalidoException("Informe a nova data e o novo horário.");
        }
        p.setDataSugerida(novaData);
        p.setHorarioSugerido(novoHorario);
        p.setMotivoReagendamento(motivo);
        p.setStatus(StatusPedido.REAGENDAMENTO_SOLICITADO);
        p.registrarHistorico("Cliente pediu reagendamento para " + p.getSugestaoReagendamentoResumo() + ".");
        salvar();
    }

    public void aprovarReagendamento(String id, LocalDate data, String horario) {
        Pedido p = exigir(id);
        LocalDate finalData = data != null ? data : p.getDataSugerida();
        if (finalData == null) throw new PedidoInvalidoException("Informe a nova data.");
        String finalHora = (horario == null || horario.isBlank()) ? p.getHorarioPrevisto() : horario;
        p.setDataPrevista(finalData);
        p.setHorarioPrevisto(finalHora);
        p.setDataSugerida(null);
        p.setHorarioSugerido("");
        p.setFoiReagendado(true);
        p.setStatus(StatusPedido.REAGENDADO);
        p.registrarHistorico("Empresa aprovou reagendamento para " + p.getDataHorarioResumo() + ".");
        salvar();
    }

    public void reatribuirEntregador(String id, String novoEntId, String nomeEnt) {
        Pedido p = exigir(id);
        p.setEntregadorId(novoEntId);
        p.registrarHistorico("Entregador atribuído: " + nomeEnt + ".");
        salvar();
    }

    public void enviarParaTentativa(String id) {
        Pedido p = exigir(id);
        if (p.getEntregadorId() == null) throw new PedidoInvalidoException("Atribua um entregador primeiro.");
        p.setStatus(StatusPedido.EM_ROTA);
        p.registrarHistorico("Pedido liberado para tentativa de entrega.");
        salvar();
    }

    public void validarEConcluirEntrega(String id, String codigo, String recebidoPor, String entregador)
            throws CodigoConfirmacaoInvalidoException {
        Pedido p = exigir(id);
        if (codigo == null || !p.getCodigoConfirmacao().equalsIgnoreCase(codigo.trim())) {
            throw new CodigoConfirmacaoInvalidoException(
                    "Código inválido! Confira o código com o destinatário ou pessoa autorizada.");
        }
        String receptor = (recebidoPor == null || recebidoPor.isBlank()) ? "Destinatário" : recebidoPor;
        p.setRecebidoPor(receptor);
        p.setStatus(StatusPedido.ENTREGUE);
        p.registrarHistorico("Entregue por " + entregador + " (código validado). Recebido por: " + receptor + ".");
        salvar();
    }

    public void registrarTentativaMalsucedida(String id, String motivo, String obs, String entregador) {
        Pedido p = exigir(id);
        if (motivo == null || motivo.isBlank()) throw new PedidoInvalidoException("Selecione o motivo.");
        p.getMotivosInsucesso().add(motivo.trim());
        p.setStatus(StatusPedido.NAO_REALIZADO);
        String detalhe = (obs == null || obs.isBlank()) ? "" : " (" + obs.trim() + ")";
        p.registrarHistorico("Tentativa malsucedida por " + entregador + ". Motivo: " + motivo + detalhe + ".");
        salvar();
    }

    public ArrayList<Pedido> listarPorEmpresa(String empId) {
        ArrayList<Pedido> res = new ArrayList<>();
        for (Pedido p : listaPedidos) if (p.getEmpresaId().equals(empId)) res.add(p);
        return res;
    }

    public ArrayList<Pedido> listarPorCliente(String cliId) {
        ArrayList<Pedido> res = new ArrayList<>();
        for (Pedido p : listaPedidos) if (p.getClienteId().equals(cliId)) res.add(p);
        return res;
    }

    public ArrayList<Pedido> listarPorEntregador(String entId) {
        ArrayList<Pedido> res = new ArrayList<>();
        for (Pedido p : listaPedidos) if (entId != null && entId.equals(p.getEntregadorId())) res.add(p);
        // ordena por data prevista
        for (int i = 0; i < res.size() - 1; i++) {
            for (int j = i + 1; j < res.size(); j++) {
                if (res.get(j).getDataPrevista().isBefore(res.get(i).getDataPrevista())) {
                    Pedido aux = res.get(i);
                    res.set(i, res.get(j));
                    res.set(j, aux);
                }
            }
        }
        return res;
    }

    public ArrayList<String> gerarNotificacoesCliente(String cliId) {
        ArrayList<String> avisos = new ArrayList<>();
        for (Pedido p : listarPorCliente(cliId)) {
            if (p.getStatus() == StatusPedido.AGUARDANDO_CONFIRMACAO || p.getStatus() == StatusPedido.PENDENTE) {
                avisos.add("Confirme sua disponibilidade para \"" + p.getDescricao() + "\" (" + p.getDataHorarioResumo() + ").");
            } else if (p.getStatus() == StatusPedido.EM_ROTA) {
                avisos.add("Entrega em andamento: tenha em mãos o código " + p.getCodigoConfirmacao() + ".");
            } else if (p.getStatus() == StatusPedido.REAGENDADO) {
                avisos.add("Reagendamento aprovado: \"" + p.getDescricao() + "\" para " + p.getDataHorarioResumo() + ".");
            }
        }
        return avisos;
    }
}
