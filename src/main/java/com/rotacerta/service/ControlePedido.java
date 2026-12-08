package com.rotacerta.service;

import com.rotacerta.exception.CodigoConfirmacaoInvalidoException;
import com.rotacerta.exception.PedidoInvalidoException;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.IPedido;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.RepositorioPedido;
import com.rotacerta.model.StatusPedido;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;

public class ControlePedido {
    private IPedido repositorio;
    private ArrayList<Pedido> listaPedidos;

    public ControlePedido() {
        this(new RepositorioPedido());
    }

    public ControlePedido(IPedido repositorio) {
        this.repositorio = repositorio;
        ArrayList<Pedido> carregados = repositorio.listarTodos();
        this.listaPedidos = carregados == null ? new ArrayList<>() : new ArrayList<>(carregados);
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

    private void exigirEntregadorDoPedido(Pedido pedido, String entregadorId) {
        if (pedido.getEntregadorId() == null) {
            throw new PedidoInvalidoException("Este pedido ainda não possui entregador atribuído.");
        }
        if (entregadorId == null || !pedido.getEntregadorId().equals(entregadorId)) {
            throw new PedidoInvalidoException("Este pedido está atribuído a outro entregador.");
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

    public void validarDisponibilidadeELimite(Entregador entregador) {
        if (entregador == null) return;
        if (!entregador.isDisponivel()) {
            throw new PedidoInvalidoException(
                    "O entregador " + entregador.getNome() + " está indisponível no momento.");
        }
        int ativas = contarAtivas(entregador.getId());
        if (ativas >= entregador.getLimiteEntregas()) {
            throw new PedidoInvalidoException(
                    "O entregador " + entregador.getNome() + " não consegue fazer mais entregas (limite de "
                            + entregador.getLimiteEntregas() + " atingido).");
        }
    }

    private String gerarProximoId() {
        int maior = 0;
        for (Pedido p : listaPedidos) {
            if (p.getId().startsWith("PED-")) {
                try {
                    int num = Integer.parseInt(p.getId().substring(4));
                    if (num > maior) maior = num;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "PED-" + (maior + 1);
    }

    public Pedido cadastrarPedido(String descricao, String empresaId, String clienteId, Entregador entregador,
                                  String endereco, LocalDate dataPrevista, String horario, String nomeEmpresa) {
        if (empresaId == null || empresaId.isBlank()) throw new PedidoInvalidoException("Empresa inválida.");
        if (descricao == null || descricao.isBlank()) throw new PedidoInvalidoException("Informe o nome/descrição do pedido.");
        if (clienteId == null || clienteId.isBlank()) throw new PedidoInvalidoException("Selecione o cliente.");
        if (endereco == null || endereco.isBlank()) throw new PedidoInvalidoException("Informe o local de entrega.");
        if (dataPrevista == null) throw new PedidoInvalidoException("Informe a data prevista.");

        validarDisponibilidadeELimite(entregador);

        String id = gerarProximoId();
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
        if (pedido.getStatus() == StatusPedido.EM_ROTA) {
            throw new PedidoInvalidoException("O pedido já está em rota de entrega.");
        }
        pedido.setStatus(StatusPedido.CONFIRMADO);
        pedido.registrarHistorico("Cliente confirmou disponibilidade para " + pedido.getDataHorarioResumo() + ".");
        salvar();
    }

    public void registrarIndisponivel(String pedidoId, String motivo, LocalDate novaData, String novoHorario) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        if (pedido.getStatus() == StatusPedido.EM_ROTA) {
            throw new PedidoInvalidoException("Não é possível marcar indisponibilidade enquanto o pedido está em rota.");
        }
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
        if (pedido.getStatus() == StatusPedido.EM_ROTA) {
            throw new PedidoInvalidoException("Finalize ou registre a tentativa antes de reagendar um pedido em rota.");
        }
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

    public void aceitarEntrega(String pedidoId, String entregadorId, String nomeEntregador) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        exigirEntregadorDoPedido(pedido, entregadorId);
        pedido.setEntregadorAceitou(true);
        pedido.setLiberouTroca(false);
        pedido.registrarHistorico("Entregador " + nomeEntregador + " confirmou que fará a entrega.");
        salvar();
    }

    public void liberarEntrega(String pedidoId, String entregadorId, String nomeEntregador) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        exigirEntregadorDoPedido(pedido, entregadorId);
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
            throw new PedidoInvalidoException("Impossível reatribuir, pois um entregador já confirmou a rota.");
        }
        if (!novoEntregador.getId().equals(pedido.getEntregadorId())) {
            validarDisponibilidadeELimite(novoEntregador);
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
        if (pedido.getEntregadorId() == null) {
            throw new PedidoInvalidoException("Atribua um entregador primeiro.");
        }
        if (pedido.getStatus() == StatusPedido.INDISPONIVEL || pedido.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
            throw new PedidoInvalidoException("Cliente indisponível. Aprove ou defina um reagendamento antes de enviar para tentativa.");
        }
        pedido.setStatus(StatusPedido.EM_ROTA);
        pedido.registrarHistorico("Pedido liberado para tentativa de entrega.");
        salvar();
    }

    public void validarEntrega(String pedidoId, String codigoDigitado, String recebidoPor,
                               String entregadorId, String nomeEntregador)
            throws CodigoConfirmacaoInvalidoException {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        exigirEntregadorDoPedido(pedido, entregadorId);
        if (pedido.getStatus() == StatusPedido.INDISPONIVEL || pedido.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
            throw new PedidoInvalidoException("Não é possível concluir um pedido marcado como indisponível ou aguardando reagendamento.");
        }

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

    public void registrarFalha(String pedidoId, String motivo, String observacao,
                               String entregadorId, String nomeEntregador) {
        Pedido pedido = exigirPedido(pedidoId);
        bloquearSeEntregue(pedido);
        exigirEntregadorDoPedido(pedido, entregadorId);
        if (motivo == null || motivo.isBlank()) throw new PedidoInvalidoException("Selecione o motivo.");

        pedido.adicionarMotivoInsucesso(motivo);
        pedido.setStatus(StatusPedido.NAO_REALIZADO);
        String detalhe = (observacao == null || observacao.isBlank()) ? "" : " (" + observacao.trim() + ")";
        pedido.registrarHistorico("Tentativa malsucedida por " + nomeEntregador + ". Motivo: " + motivo.trim() + detalhe + ".");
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
            if (entregadorId != null && entregadorId.equals(pedido.getEntregadorId())) {
                resultado.add(pedido);
            }
        }
        resultado.sort(Comparator.comparing(Pedido::getDataPrevista));
        return resultado;
    }
}