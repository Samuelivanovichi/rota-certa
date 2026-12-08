package com.rotacerta.view;

import com.rotacerta.exception.CodigoConfirmacaoInvalidoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.service.SessaoSistema;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.util.ArrayList;

public class TelaEntregadorController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private VBox cardLista, cardDetalhe, boxDisponibilidade, boxValidacao, boxInsucesso;
    @FXML private Label lblTituloTopo, lblNomeEntregador, lblTituloPed, lblStatusBadge, lblAvisoDisp, lblDadosDest;
    @FXML private ComboBox<String> cbFiltro, cbRecebidoPor, cbMotivo;
    @FXML private Button btnAtualizar, btnSair, btnAceitarEntrega, btnLiberarEntrega, btnConfirmar, btnInsucesso;
    @FXML private ListView<Pedido> listaEntregas;
    @FXML private ListView<String> listaAutorizados;
    @FXML private TextField txtCodigo, txtObs;

    private SessaoSistema sessao;
    private Entregador entregadorLogado;
    private Pedido pedidoSelecionado;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Entregador) {
            entregadorLogado = (Entregador) sessao.getUsuarioLogado();
        }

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

        if (entregadorLogado != null) {
            lblNomeEntregador.setText(entregadorLogado.getNome() + " - " + entregadorLogado.getVeiculo());
        }

        cbFiltro.getItems().addAll("Em andamento", "Todos", "Concluídos");
        cbFiltro.getSelectionModel().selectFirst();
        cbFiltro.valueProperty().addListener((obs, antigo, novo) -> carregarEntregas());

        cbMotivo.getItems().addAll("Destinatário ausente", "Endereço incorreto", "Recusa no recebimento", "Local fechado");
        cbMotivo.getSelectionModel().selectFirst();

        listaEntregas.setCellFactory(lista -> new ListCell<Pedido>() {
            @Override
            protected void updateItem(Pedido pedido, boolean vazio) {
                super.updateItem(pedido, vazio);
                if (vazio || pedido == null) {
                    setText(null);
                } else {
                    String nomeCliente = sessao.getControleUsuario().buscarNomePorId(pedido.getClienteId());
                    setText(pedido.getDescricao() + " - " + nomeCliente);
                }
            }
        });

        listaEntregas.getSelectionModel().selectedItemProperty().addListener((obs, antigo, pedido) -> mostrarPedido(pedido));
        carregarEntregas();
    }

    private void carregarEntregas() {
        if (entregadorLogado == null) return;
        ArrayList<Pedido> todos = sessao.getControlePedido().listarPorEntregador(entregadorLogado.getId());
        ArrayList<Pedido> filtrados = new ArrayList<>();
        String filtro = cbFiltro.getValue();
        for (Pedido pedido : todos) {
            if ("Em andamento".equals(filtro) && pedido.getStatus() == StatusPedido.ENTREGUE) continue;
            if ("Concluídos".equals(filtro) && pedido.getStatus() != StatusPedido.ENTREGUE) continue;
            filtrados.add(pedido);
        }
        listaEntregas.getItems().setAll(filtrados);
        if (!filtrados.isEmpty()) {
            listaEntregas.getSelectionModel().selectFirst();
            mostrarPedido(filtrados.get(0));
        } else {
            mostrarPedido(null);
        }
    }

    private void mostrarPedido(Pedido pedido) {
        pedidoSelecionado = pedido;
        txtCodigo.clear();
        txtObs.clear();

        if (pedido == null) {
            lblTituloPed.setText("Nenhum pedido selecionado");
            lblStatusBadge.setText("-");
            lblAvisoDisp.setText("Selecione um pedido à esquerda.");
            lblDadosDest.setText("-");
            listaAutorizados.getItems().clear();
            cbRecebidoPor.getItems().clear();
            btnAceitarEntrega.setDisable(true);
            btnLiberarEntrega.setDisable(true);
            btnConfirmar.setDisable(true);
            btnInsucesso.setDisable(true);
            return;
        }

        lblTituloPed.setText(pedido.getDescricao());
        EstiloUi.badgeStatus(lblStatusBadge, pedido.getStatus());

        if (pedido.getStatus() == StatusPedido.CONFIRMADO || pedido.getStatus() == StatusPedido.EM_ROTA) {
            EstiloUi.cartao(boxDisponibilidade, Color.web("#DCFCE7"), Color.web("#DCFCE7"));
            lblAvisoDisp.setText("PRESENÇA CONFIRMADA pelo cliente para " + pedido.getDataHorarioResumo());
        } else if (pedido.getStatus() == StatusPedido.INDISPONIVEL || pedido.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
            EstiloUi.cartao(boxDisponibilidade, Color.web("#FEE2E2"), Color.web("#FEE2E2"));
            lblAvisoDisp.setText("ATENÇÃO: Cliente indisponível ou solicitou reagendamento.");
        } else {
            EstiloUi.cartao(boxDisponibilidade, Color.web("#FEF3C7"), Color.web("#FEF3C7"));
            lblAvisoDisp.setText("Status: " + pedido.getStatus().getDescricao());
        }

        String situacao = pedido.isEntregadorAceitou()
                ? "Confirmada por você (empresa não pode reatribuir)"
                : (pedido.isLiberouTroca() ? "Liberada para reatribuição pela empresa" : "Aguardando sua confirmação");

        Cliente cliente = sessao.getControleUsuario().buscarClientePorId(pedido.getClienteId());
        String nomeEmpresa = sessao.getControleUsuario().buscarNomePorId(pedido.getEmpresaId());
        lblDadosDest.setText("Empresa: " + nomeEmpresa
                + "\nDestinatário: " + (cliente == null ? "-" : cliente.getNome() + " (" + cliente.getTelefone() + ")")
                + "\nEndereço: " + pedido.getEnderecoEntrega()
                + "\nPrevisão: " + pedido.getDataHorarioResumo()
                + "\nSituação da entrega: " + situacao);

        ArrayList<String> autorizados = new ArrayList<>();
        ArrayList<String> receptores = new ArrayList<>();
        if (cliente != null) {
            receptores.add(cliente.getNome() + " (Destinatário)");
            for (PessoaAutorizada pessoa : cliente.getPessoasAutorizadas()) {
                autorizados.add(pessoa.toString());
                receptores.add(pessoa.getNome() + " (" + pessoa.getParentesco() + ")");
            }
        }
        if (autorizados.isEmpty()) autorizados.add("Nenhuma pessoa terceira autorizada.");
        listaAutorizados.getItems().setAll(autorizados);
        cbRecebidoPor.getItems().setAll(receptores);
        if (!receptores.isEmpty()) cbRecebidoPor.getSelectionModel().selectFirst();

        boolean entregue = pedido.getStatus() == StatusPedido.ENTREGUE;
        btnConfirmar.setDisable(entregue);
        btnInsucesso.setDisable(entregue);
        btnAceitarEntrega.setDisable(entregue || pedido.isEntregadorAceitou());
        btnLiberarEntrega.setDisable(entregue || pedido.isLiberouTroca());
    }

    @FXML
    private void handleAceitarEntrega() {
        if (pedidoSelecionado == null || entregadorLogado == null) return;
        try {
            sessao.getControlePedido().aceitarEntrega(
                    pedidoSelecionado.getId(), entregadorLogado.getId(), entregadorLogado.getNome());
            carregarEntregas();
        } catch (IllegalArgumentException | IllegalStateException erro) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Aviso", erro.getMessage());
        }
    }

    @FXML
    private void handleLiberarEntrega() {
        if (pedidoSelecionado == null || entregadorLogado == null) return;
        try {
            sessao.getControlePedido().liberarEntrega(
                    pedidoSelecionado.getId(), entregadorLogado.getId(), entregadorLogado.getNome());
            EstiloUi.alerta(Alert.AlertType.INFORMATION, "Entrega Liberada",
                    "A empresa já pode reatribuir este pedido para outro entregador.");
            carregarEntregas();
        } catch (IllegalArgumentException | IllegalStateException erro) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Aviso", erro.getMessage());
        }
    }

    @FXML
    private void handleConfirmarEntrega() {
        if (pedidoSelecionado == null || entregadorLogado == null) return;
        try {
            sessao.getControlePedido().validarEntrega(
                    pedidoSelecionado.getId(), txtCodigo.getText(), cbRecebidoPor.getValue(),
                    entregadorLogado.getId(), entregadorLogado.getNome());
            EstiloUi.alerta(Alert.AlertType.INFORMATION, "Entrega Concluída", "Código validado! Entrega registrada.");
            carregarEntregas();
        } catch (CodigoConfirmacaoInvalidoException erro) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Código Inválido", erro.getMessage());
        } catch (IllegalArgumentException | IllegalStateException erro) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Aviso", erro.getMessage());
        }
    }

    @FXML
    private void handleRegistrarInsucesso() {
        if (pedidoSelecionado == null || entregadorLogado == null) return;
        try {
            sessao.getControlePedido().registrarFalha(
                    pedidoSelecionado.getId(), cbMotivo.getValue(), txtObs.getText(),
                    entregadorLogado.getId(), entregadorLogado.getNome());
            EstiloUi.alerta(Alert.AlertType.INFORMATION, "Tentativa Registrada", "Motivo salvo no histórico.");
            carregarEntregas();
        } catch (IllegalArgumentException | IllegalStateException erro) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Aviso", erro.getMessage());
        }
    }

    @FXML
    private void handleVerHistorico() {
        EstiloUi.mostrarHistorico(pedidoSelecionado, false);
    }

    @FXML
    private void handleAtualizar() {
        carregarEntregas();
    }

    @FXML
    private void handleSair() {
        sessao.encerrarSessao();
        try {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaLoginCadastro.fxml");
        } catch (IOException erro) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro de Navegação", "Não foi possível carregar a tela de login: " + erro.getMessage());
        }
    }
}