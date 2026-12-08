package com.rotacerta.controller;

import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.RepositorioPedido;
import com.rotacerta.model.StatusPedido;

import java.time.LocalDate;
import java.util.ArrayList;

public class ControlePedido {
    private RepositorioPedido repositorio;
    private ArrayList<Pedido> listaPedidos;

    public ControlePedido() {
        this(new RepositorioPedido());
    }

    public ControlePedido(RepositorioPedido repositorio) {
        this.repositorio = repositorio;
        this.listaPedidos = repositorio.listarTodos();
    }

    public void salvar() {
        repositorio.salvarTodos(listaPedidos);
    }

    public void substituirTodos(ArrayList<Pedido> novosPedidos) {
        listaPedidos = new ArrayList<>(novosPedidos);
        salvar();
    }

    public ArrayList<Pedido> listarTodos() {
        return new ArrayList<>(listaPedidos);
    }

    public Pedido buscarPorId(String id) {
        if (id == null) return null;
        for (Pedido pedido : listaPedidos) {
            if (pedido.getId().equals(id)) return pedido;
        }
        return null;
    }

    private Pedido exigirPedido(String id) {
        Pedido pedido = buscarPorId(id);
        if (pedido == null) throw new PedidoInvalidoException("Pedido não encontrado.");
        return pedido;
    }

    private void bloquearSeEntregue(Pedido pedido) {
        if (pedido.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Este pedido já foi entregue e não pode mais ser alterado.");
        }
    }

    public int contarAtivas(String entregadorId) {
        if (entregadorId == null) return 0;
        int total = 0;
        for (Pedido pedido : listaPedidos) {
            if (entregadorId.equals(pedido.getEntregadorId()) && pedido.getStatus() != StatusPedido.ENTREGUE) {
                total++;
            }
        }
        return total;
    }

    public void validarLimite(Entregador entregador) {
        if (entregador == null) return;
        int ativas = contarAtivas(entregador.getId());
        if (ativas >= entregador.getLimiteEntregas()) {
            throw new PedidoInvalidoException(
                    "O entregador " + entregador.getNome() + " não consegue fazer mais entregas (limite de "
                            + entregador.getLimiteEntregas() + " atingido).");
        }
    }

    public Pedido cadastrarPedido(String descricao, String empresaId, String clienteId, Entregador entregador,
                                  String endereco, LocalDate dataPrevista, String horario, String nomeEmpresa) {
        if (descricao == null || descricao.isBlank()) throw new PedidoInvalidoException("Informe o nome/descrição do pedido.");
        if (clienteId == null || clienteId.isBlank()) throw new PedidoInvalidoException("Selecione o cliente.");
        if (endereco == null || endereco.isBlank()) throw new PedidoInvalidoException("Informe o local de entrega.");
        if (dataPrevista == null) throw new PedidoInvalidoException("Informe a data prevista.");

        validarLimite(entregador);

        String id = "PED-" + (listaPedidos.size() + 1);
        String entregadorId = entregador == null ? null : entregador.getId();
        Pedido pedido = new Pedido(id, descricao, Pedido.gerarCodigo(), empresaId, clienteId, entregadorId,
                endereco, LocalDate.now(), dataPrevista, horario, StatusPedido.AGUARDANDO_CONFIRMACAO);
        pedido.registrarHistorico("Pedido cadastrado por " + nomeEmpresa + ".");
        listaPedidos.add(pedido);
        salvar();
        return pedido;
    }

    public void marcarDisponivel(String pedidoId) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        pedido.setStatus(StatusPedido.CONFIRMADO);
        pedido.registrarHistorico("Cliente confirmou disponibilidade para " + pedido.getDataHorarioResumo() + ".");
        salvar();
    }

    public void registrarIndisponivel(String pedidoId, String motivo, LocalDate novaData, String novoHorario) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        if (motivo == null || motivo.isBlank()) {
            throw new PedidoInvalidoException("Informe o motivo da indisponibilidade.");
        }
        pedido.setMotivoReagendamento(motivo.trim());

        if (novaData != null && novoHorario != null && !novoHorario.isBlank()) {
            pedido.setDataSugerida(novaData);
            pedido.setHorarioSugerido(novoHorario);
            pedido.setStatus(StatusPedido.REAGENDAMENTO_SOLICITADO);
            pedido.registrarHistorico("Cliente indisponível (" + motivo.trim()
                    + "). Solicitou reagendamento para " + pedido.getSugestaoReagendamentoResumo() + ".");
        } else {
            pedido.setStatus(StatusPedido.INDISPONIVEL);
            pedido.registrarHistorico("Cliente marcou indisponibilidade. Motivo: " + motivo.trim() + ".");
        }
        salvar();
    }

    public void aprovarReagendamento(String pedidoId, LocalDate novaData, String novoHorario) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        LocalDate dataFinal = novaData != null ? novaData : pedido.getDataSugerida();
        if (dataFinal == null) throw new PedidoInvalidoException("Informe a nova data.");
        String horaFinal = (novoHorario == null || novoHorario.isBlank()) ? pedido.getHorarioPrevisto() : novoHorario;

        pedido.setDataPrevista(dataFinal);
        pedido.setHorarioPrevisto(horaFinal);
        pedido.setDataSugerida(null);
        pedido.setHorarioSugerido("");
        pedido.setFoiReagendado(true);
        pedido.setStatus(StatusPedido.REAGENDADO);
        pedido.registrarHistorico("Empresa aprovou reagendamento para " + pedido.getDataHorarioResumo() + ".");
        salvar();
    }

    public void aceitarEntrega(String pedidoId, String nomeEntregador) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        pedido.setEntregadorAceitou(true);
        pedido.setLiberouTroca(false);
        pedido.registrarHistorico("Entregador " + nomeEntregador + " confirmou que fará a entrega.");
        salvar();
    }

    public void liberarEntrega(String pedidoId, String nomeEntregador) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        pedido.setEntregadorAceitou(false);
        pedido.setLiberouTroca(true);
        pedido.registrarHistorico("Entregador " + nomeEntregador + " informou que não poderá fazer e liberou para reatribuição.");
        salvar();
    }

    public void reatribuirEntregador(String pedidoId, Entregador novoEntregador) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        if (novoEntregador == null) throw new PedidoInvalidoException("Selecione um entregador.");

        if (pedido.isEntregadorAceitou() && !pedido.isLiberouTroca()) {
            throw new PedidoInvalidoException("Impossível reatribuir, pois um entregador já está em rota.");
        }
        if (!novoEntregador.getId().equals(pedido.getEntregadorId())) {
            validarLimite(novoEntregador);
        }

        pedido.setEntregadorId(novoEntregador.getId());
        pedido.setEntregadorAceitou(false);
        pedido.setLiberouTroca(false);
        pedido.registrarHistorico("Pedido reatribuído para o entregador: " + novoEntregador.getNome() + ".");
        salvar();
    }

    public void enviarParaTentativa(String pedidoId) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        if (pedido.getEntregadorId() == null) throw new PedidoInvalidoException("Atribua um entregador primeiro.");
        pedido.setStatus(StatusPedido.EM_ROTA);
        pedido.registrarHistorico("Pedido liberado para tentativa de entrega.");
        salvar();
    }

    public void validarEntrega(String pedidoId, String codigoDigitado, String recebidoPor, String nomeEntregador)
            throws CodigoConfirmacaoInvalidoException {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        String codigoEsperado = pedido.getCodigoConfirmacao().toUpperCase().replace("RC-", "").trim();
        String codigoInformado = codigoDigitado == null ? "" : codigoDigitado.trim().toUpperCase().replace("RC-", "");
        if (codigoInformado.isBlank() || !codigoEsperado.equals(codigoInformado)) {
            throw new CodigoConfirmacaoInvalidoException(
                    "Código inválido! Peça os 4 dígitos ao destinatário ou pessoa autorizada.");
        }
        String receptor = (recebidoPor == null || recebidoPor.isBlank()) ? "Destinatário" : recebidoPor;
        pedido.setRecebidoPor(receptor);
        pedido.setStatus(StatusPedido.ENTREGUE);
        pedido.registrarHistorico("Entregue por " + nomeEntregador + " com código validado. Recebido por: " + receptor + ".");
        salvar();
    }

    public void registrarFalha(String pedidoId, String motivo, String observacao, String nomeEntregador) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        if (motivo == null || motivo.isBlank()) throw new PedidoInvalidoException("Selecione o motivo.");
        pedido.getMotivosInsucesso().add(motivo.trim());
        pedido.setStatus(StatusPedido.NAO_REALIZADO);
        String detalhe = (observacao == null || observacao.isBlank()) ? "" : " (" + observacao.trim() + ")";
        pedido.registrarHistorico("Tentativa malsucedida por " + nomeEntregador + ". Motivo: " + motivo + detalhe + ".");
        salvar();
    }

    public ArrayList<Pedido> listarPorEmpresa(String empresaId) {
        ArrayList<Pedido> resultado = new ArrayList<>();
        for (Pedido pedido : listaPedidos) {
            if (pedido.getEmpresaId().equals(empresaId)) resultado.add(pedido);
        }
        return resultado;
    }

    public ArrayList<Pedido> listarPorCliente(String clienteId) {
        ArrayList<Pedido> resultado = new ArrayList<>();
        for (Pedido pedido : listaPedidos) {
            if (pedido.getClienteId().equals(clienteId)) resultado.add(pedido);
        }
        return resultado;
    }

    public ArrayList<Pedido> listarPorEntregador(String entregadorId) {
        ArrayList<Pedido> resultado = new ArrayList<>();
        for (Pedido pedido : listaPedidos) {
            if (entregadorId != null && entregadorId.equals(pedido.getEntregadorId())) resultado.add(pedido);
        }
        for (int i = 0; i < resultado.size() - 1; i++) {
            for (int j = i + 1; j < resultado.size(); j++) {
                if (resultado.get(j).getDataPrevista().isBefore(resultado.get(i).getDataPrevista())) {
                    Pedido temp = resultado.get(i);
                    resultado.set(i, resultado.get(j));
                    resultado.set(j, temp);
                }
            }
        }
        return resultado;
    }
}
