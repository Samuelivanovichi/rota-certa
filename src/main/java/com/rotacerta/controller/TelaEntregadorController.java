package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.util.EstiloUi;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.util.ArrayList;

// Tela 05 (Entregador): Pedidos atribuidos, disponibilidade, autorizados, validacao de codigo e insucesso
public class TelaEntregadorController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private VBox cardLista, cardDetalhe, boxDisponibilidade, boxValidacao, boxInsucesso;
    @FXML private Label lblTituloTopo, lblNomeEntregador, lblResumo, lblTituloPed, lblStatusBadge, lblAvisoDisp, lblDadosDest;
    @FXML private ComboBox<String> cbFiltro, cbRecebidoPor, cbMotivo;
    @FXML private Button btnAtualizar, btnSair, btnConfirmar, btnInsucesso;
    @FXML private ListView<Pedido> listaEntregas;
    @FXML private ListView<String> listaAutorizados;
    @FXML private TextField txtCodigo, txtObs;

    private SessaoSistema sessao;
    private Entregador entregador;
    private Pedido pedidoAtual;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Entregador) entregador = (Entregador) sessao.getUsuarioLogado();

        EstiloUi.fundo(raizPane, EstiloUi.FUNDO, 0);
        EstiloUi.fundo(barraTopo, EstiloUi.TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeEntregador.setTextFill(Color.web("#CBD5E1"));
        EstiloUi.cartao(cardLista);
        EstiloUi.cartao(cardDetalhe);
        EstiloUi.cartao(boxValidacao, Color.web("#EFF6FF"), Color.web("#EFF6FF"));
        EstiloUi.cartao(boxInsucesso, Color.web("#FFF7ED"), Color.web("#FFF7ED"));

        EstiloUi.botao(btnAtualizar, EstiloUi.CINZA);
        EstiloUi.botao(btnSair, EstiloUi.VERMELHO);
        EstiloUi.botao(btnConfirmar, EstiloUi.VERDE);
        EstiloUi.botao(btnInsucesso, EstiloUi.VERMELHO);

        if (entregador != null) lblNomeEntregador.setText(entregador.getNome() + " • " + entregador.getVeiculo());

        cbFiltro.getItems().addAll("Em andamento", "Todos", "Concluídos");
        cbFiltro.getSelectionModel().selectFirst();
        cbFiltro.valueProperty().addListener((o, a, b) -> carregarEntregas());

        cbMotivo.getItems().addAll("Destinatário ausente", "Endereço incorreto", "Recusa no recebimento", "Local fechado");
        cbMotivo.getSelectionModel().selectFirst();

        listaEntregas.getSelectionModel().selectedItemProperty().addListener((o, a, p) -> mostrarPedido(p));
        carregarEntregas();
    }

    private void carregarEntregas() {
        if (entregador == null) return;
        ArrayList<Pedido> todos = sessao.getControlePedido().listarPorEntregador(entregador.getId());
        ArrayList<Pedido> filtrados = new ArrayList<>();
        String f = cbFiltro.getValue();
        for (Pedido p : todos) {
            if ("Em andamento".equals(f) && p.getStatus() == StatusPedido.ENTREGUE) continue;
            if ("Concluídos".equals(f) && p.getStatus() != StatusPedido.ENTREGUE) continue;
            filtrados.add(p);
        }
        listaEntregas.getItems().setAll(filtrados);
        lblResumo.setText(filtrados.size() + " de " + todos.size() + " pedido(s)");
        if (!filtrados.isEmpty()) {
            listaEntregas.getSelectionModel().selectFirst();
            mostrarPedido(filtrados.get(0));
        } else {
            mostrarPedido(null);
        }
    }

    private void mostrarPedido(Pedido p) {
        pedidoAtual = p;
        txtCodigo.clear();
        txtObs.clear();
        if (p == null) {
            lblTituloPed.setText("Nenhum pedido selecionado");
            lblStatusBadge.setText("-");
            lblAvisoDisp.setText("Selecione um pedido à esquerda.");
            lblDadosDest.setText("-");
            listaAutorizados.getItems().clear();
            cbRecebidoPor.getItems().clear();
            return;
        }

        lblTituloPed.setText(p.getId() + " — " + p.getDescricao());
        EstiloUi.badgeStatus(lblStatusBadge, p.getStatus());

        if (p.getStatus() == StatusPedido.CONFIRMADO || p.getStatus() == StatusPedido.EM_ROTA) {
            EstiloUi.cartao(boxDisponibilidade, Color.web("#DCFCE7"), Color.web("#DCFCE7"));
            lblAvisoDisp.setText("PRESENÇA CONFIRMADA pelo cliente para " + p.getDataHorarioResumo());
        } else if (p.getStatus() == StatusPedido.INDISPONIVEL || p.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
            EstiloUi.cartao(boxDisponibilidade, Color.web("#FEE2E2"), Color.web("#FEE2E2"));
            lblAvisoDisp.setText("ATENÇÃO: Cliente indisponível ou solicitou reagendamento.");
        } else {
            EstiloUi.cartao(boxDisponibilidade, Color.web("#FEF3C7"), Color.web("#FEF3C7"));
            lblAvisoDisp.setText("Status: " + p.getStatus().getDescricao());
        }

        Cliente cli = sessao.getControleUsuario().buscarClientePorId(p.getClienteId());
        String emp = sessao.getControleUsuario().buscarNomePorId(p.getEmpresaId());
        lblDadosDest.setText("Empresa: " + emp
                + "\nDestinatário: " + (cli == null ? "-" : cli.getNome() + " (" + cli.getTelefone() + ")")
                + "\nEndereço: " + p.getEnderecoEntrega()
                + "\nPrevisão: " + p.getDataHorarioResumo());

        ArrayList<String> auts = new ArrayList<>();
        ArrayList<String> receptores = new ArrayList<>();
        if (cli != null) {
            receptores.add(cli.getNome() + " (Destinatário)");
            for (PessoaAutorizada pa : cli.getPessoasAutorizadas()) {
                auts.add(pa.toString());
                receptores.add(pa.getNome() + " (" + pa.getParentesco() + ")");
            }
        }
        if (auts.isEmpty()) auts.add("Nenhuma pessoa terceira autorizada.");
        listaAutorizados.getItems().setAll(auts);
        cbRecebidoPor.getItems().setAll(receptores);
        if (!receptores.isEmpty()) cbRecebidoPor.getSelectionModel().selectFirst();

        boolean entregue = p.getStatus() == StatusPedido.ENTREGUE;
        btnConfirmar.setDisable(entregue);
        btnInsucesso.setDisable(entregue);
    }

    @FXML
    private void handleConfirmarEntrega() {
        if (pedidoAtual == null) return;
        try {
            sessao.getControlePedido().validarEConcluirEntrega(
                    pedidoAtual.getId(), txtCodigo.getText(), cbRecebidoPor.getValue(), entregador.getNome());
            EstiloUi.alerta(Alert.AlertType.INFORMATION, "Entrega Concluída", "Código validado! Entrega registrada.");
            carregarEntregas();
        } catch (CodigoConfirmacaoInvalidoException e) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Código Inválido", e.getMessage());
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Aviso", e.getMessage());
        }
    }

    @FXML
    private void handleRegistrarInsucesso() {
        if (pedidoAtual == null) return;
        try {
            sessao.getControlePedido().registrarTentativaMalsucedida(
                    pedidoAtual.getId(), cbMotivo.getValue(), txtObs.getText(), entregador.getNome());
            EstiloUi.alerta(Alert.AlertType.INFORMATION, "Tentativa Registrada", "Motivo salvo no histórico.");
            carregarEntregas();
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Aviso", e.getMessage());
        }
    }

    @FXML private void handleVerHistorico() { EstiloUi.mostrarHistorico(pedidoAtual); }
    @FXML private void handleAtualizar() { carregarEntregas(); }

    @FXML
    private void handleSair() {
        sessao.encerrarSessao();
        try { TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaLoginCadastro.fxml"); }
        catch (IOException ignored) {}
    }
}
