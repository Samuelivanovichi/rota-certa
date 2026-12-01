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
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.IOException;
import java.util.ArrayList;

// Tela 05 (Entregador): Pedidos atribuidos, disponibilidade, pessoas autorizadas, validacao de codigo e insucesso
public class TelaEntregadorController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private Label lblTituloTopo;
    @FXML private Label lblNomeEntregador;
    @FXML private ComboBox<String> cbFiltroEntregador;
    @FXML private Button btnAtualizar;
    @FXML private Button btnSair;

    @FXML private VBox cardListaEntregas;
    @FXML private Label lblResumoEntregas;
    @FXML private ListView<Pedido> listaEntregas;

    @FXML private VBox cardDetalheEntrega;
    @FXML private Label lblEntPedidoTitulo;
    @FXML private Label lblEntStatusBadge;
    @FXML private VBox boxDisponibilidade;
    @FXML private Label lblEntDisponibilidadeAviso;
    @FXML private Label lblEntEmpresa;
    @FXML private Label lblEntCliente;
    @FXML private Label lblEntTelefone;
    @FXML private Label lblEntEndereco;
    @FXML private Label lblEntDataHora;
    @FXML private ListView<String> listaAutorizadosEntrega;

    @FXML private VBox boxValidacaoCodigo;
    @FXML private ComboBox<String> cbRecebidoPor;
    @FXML private TextField txtCodigoValidacao;
    @FXML private Button btnConfirmarEntrega;
    @FXML private Label lblFeedbackValidacao;

    @FXML private VBox boxInsucesso;
    @FXML private ComboBox<String> cbMotivoInsucesso;
    @FXML private TextField txtObsInsucesso;
    @FXML private Button btnRegistrarInsucesso;
    @FXML private Button btnHistoricoEntrega;

    private SessaoSistema sessao;
    private Entregador entregadorLogado;
    private Pedido pedidoSelecionado;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Entregador) {
            entregadorLogado = (Entregador) sessao.getUsuarioLogado();
        }
        aplicarVisual();
        configurarComponentes();
        carregarEntregas();
    }

    private void aplicarVisual() {
        EstiloUi.aplicarFundo(raizPane, EstiloUi.FUNDO_GERAL, 0);
        EstiloUi.aplicarFundo(barraTopo, EstiloUi.FUNDO_TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeEntregador.setTextFill(Color.web("#CBD5E1"));

        EstiloUi.aplicarCartao(cardListaEntregas);
        EstiloUi.aplicarCartao(cardDetalheEntrega);
        EstiloUi.aplicarCartaoDestaque(boxValidacaoCodigo, EstiloUi.FUNDO_DESTAQUE, EstiloUi.BORDA_AZUL);
        EstiloUi.aplicarCartaoDestaque(boxInsucesso, Color.web("#FFF7ED"), Color.web("#FDBA74"));

        EstiloUi.estilizarBotao(btnAtualizar, EstiloUi.CINZA_BOTAO, Color.WHITE);
        EstiloUi.estilizarBotao(btnSair, EstiloUi.VERMELHO_ERRO, Color.WHITE);
        EstiloUi.estilizarBotao(btnConfirmarEntrega, EstiloUi.VERDE_SUCESSO, Color.WHITE);
        EstiloUi.estilizarBotao(btnRegistrarInsucesso, EstiloUi.VERMELHO_ERRO, Color.WHITE);
        EstiloUi.estilizarBotaoContorno(btnHistoricoEntrega, EstiloUi.BORDA_SUAVE, EstiloUi.TEXTO_ESCURO);
    }

    private void configurarComponentes() {
        if (entregadorLogado != null) {
            lblNomeEntregador.setText(entregadorLogado.getNome() + " • " + entregadorLogado.getVeiculo());
        }

        cbFiltroEntregador.getItems().addAll("Pendentes / Em andamento", "Todos os atribuídos", "Somente concluídos");
        cbFiltroEntregador.getSelectionModel().selectFirst();
        cbFiltroEntregador.valueProperty().addListener((obs, a, b) -> carregarEntregas());

        cbMotivoInsucesso.getItems().addAll(
                "Destinatário ausente",
                "Endereço incorreto",
                "Recusa no recebimento",
                "Local fechado / sem acesso",
                "Pessoa não autorizada sem código"
        );
        cbMotivoInsucesso.getSelectionModel().selectFirst();

        listaEntregas.setCellFactory(list -> new ListCell<Pedido>() {
            @Override
            protected void updateItem(Pedido item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    VBox box = new VBox(3);
                    Label tit = new Label(item.getDescricao());
                    tit.setFont(Font.font("System", FontWeight.BOLD, 13));

                    String nomeCliente = sessao.getControleUsuario().buscarNomePorId(item.getClienteId());
                    Label sub = new Label(nomeCliente + " • " + item.getDataHorarioResumo());
                    sub.setTextFill(EstiloUi.TEXTO_SUAVE);

                    Label disp = new Label(textoResumoDisponibilidade(item.getStatus()));
                    disp.setFont(Font.font("System", FontWeight.BOLD, 11));
                    if (item.getStatus() == StatusPedido.CONFIRMADO || item.getStatus() == StatusPedido.EM_ROTA) {
                        disp.setTextFill(EstiloUi.VERDE_SUCESSO);
                    } else if (item.getStatus() == StatusPedido.INDISPONIVEL
                            || item.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO
                            || item.getStatus() == StatusPedido.NAO_REALIZADO) {
                        disp.setTextFill(EstiloUi.VERMELHO_ERRO);
                    } else {
                        disp.setTextFill(EstiloUi.LARANJA_ALERTA);
                    }

                    Label badge = new Label();
                    EstiloUi.estilizarBadgeStatus(badge, item.getStatus());
                    box.getChildren().addAll(tit, sub, disp, badge);
                    setGraphic(box);
                }
            }
        });

        listaEntregas.getSelectionModel().selectedItemProperty().addListener((obs, antigo, novo) -> {
            pedidoSelecionado = novo;
            exibirDetalhes(novo);
        });
    }

    private String textoResumoDisponibilidade(StatusPedido st) {
        if (st == StatusPedido.CONFIRMADO || st == StatusPedido.EM_ROTA) {
            return "Cliente confirmou presença";
        }
        if (st == StatusPedido.REAGENDADO) {
            return "Entrega reagendada — confirmar no local";
        }
        if (st == StatusPedido.INDISPONIVEL || st == StatusPedido.REAGENDAMENTO_SOLICITADO) {
            return "Atenção: cliente indisponível / pediu reagendamento";
        }
        if (st == StatusPedido.ENTREGUE) {
            return "Entrega já concluída";
        }
        if (st == StatusPedido.NAO_REALIZADO) {
            return "Tentativa anterior não realizada";
        }
        return "Aguardando confirmação de disponibilidade";
    }

    private void carregarEntregas() {
        if (entregadorLogado == null) return;
        String idAnterior = pedidoSelecionado != null ? pedidoSelecionado.getId() : null;
        ArrayList<Pedido> todos = sessao.getControlePedido().listarPorEntregador(entregadorLogado.getId());
        String filtro = cbFiltroEntregador.getValue();

        ArrayList<Pedido> filtrados = new ArrayList<>();
        for (Pedido p : todos) {
            if ("Pendentes / Em andamento".equals(filtro)) {
                if (p.getStatus() != StatusPedido.ENTREGUE) {
                    filtrados.add(p);
                }
            } else if ("Somente concluídos".equals(filtro)) {
                if (p.getStatus() == StatusPedido.ENTREGUE) {
                    filtrados.add(p);
                }
            } else {
                filtrados.add(p);
            }
        }

        listaEntregas.getItems().setAll(filtrados);
        lblResumoEntregas.setText(filtrados.size() + " de " + todos.size() + " pedido(s) atribuído(s)");

        Pedido paraSelecionar = null;
        if (idAnterior != null) {
            for (Pedido p : filtrados) {
                if (p.getId().equals(idAnterior)) {
                    paraSelecionar = p;
                    break;
                }
            }
        }
        if (paraSelecionar == null && !filtrados.isEmpty()) {
            paraSelecionar = filtrados.get(0);
        }
        if (paraSelecionar != null) {
            listaEntregas.getSelectionModel().select(paraSelecionar);
            exibirDetalhes(paraSelecionar);
        } else {
            pedidoSelecionado = null;
            exibirDetalhes(null);
        }
    }

    private void exibirDetalhes(Pedido p) {
        lblFeedbackValidacao.setText("");
        txtCodigoValidacao.clear();
        txtObsInsucesso.clear();

        if (p == null) {
            lblEntPedidoTitulo.setText("Nenhum pedido selecionado");
            lblEntStatusBadge.setText("-");
            lblEntDisponibilidadeAviso.setText("Selecione um pedido atribuído à esquerda.");
            EstiloUi.aplicarCartaoDestaque(boxDisponibilidade, EstiloUi.FUNDO_GERAL, EstiloUi.BORDA_SUAVE);
            lblEntEmpresa.setText("Empresa: -");
            lblEntCliente.setText("Destinatário: -");
            lblEntTelefone.setText("Telefone: -");
            lblEntEndereco.setText("Endereço: -");
            lblEntDataHora.setText("Previsão: -");
            listaAutorizadosEntrega.getItems().clear();
            cbRecebidoPor.getItems().clear();
            btnConfirmarEntrega.setDisable(true);
            btnRegistrarInsucesso.setDisable(true);
            btnHistoricoEntrega.setDisable(true);
            return;
        }

        lblEntPedidoTitulo.setText(p.getId() + " — " + p.getDescricao());
        EstiloUi.estilizarBadgeStatus(lblEntStatusBadge, p.getStatus());

        if (p.getStatus() == StatusPedido.CONFIRMADO || p.getStatus() == StatusPedido.EM_ROTA) {
            EstiloUi.aplicarCartaoDestaque(boxDisponibilidade, Color.web("#DCFCE7"), Color.web("#22C55E"));
            lblEntDisponibilidadeAviso.setTextFill(Color.web("#166534"));
            lblEntDisponibilidadeAviso.setText("PRESENÇA CONFIRMADA: O cliente confirmou disponibilidade para "
                    + p.getDataHorarioResumo() + ".");
        } else if (p.getStatus() == StatusPedido.INDISPONIVEL || p.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
            EstiloUi.aplicarCartaoDestaque(boxDisponibilidade, Color.web("#FEE2E2"), Color.web("#EF4444"));
            lblEntDisponibilidadeAviso.setTextFill(Color.web("#991B1B"));
            lblEntDisponibilidadeAviso.setText("ATENÇÃO: Cliente informou indisponibilidade ou pediu reagendamento. Evite deslocamento sem liberação da empresa.");
        } else if (p.getStatus() == StatusPedido.ENTREGUE) {
            EstiloUi.aplicarCartaoDestaque(boxDisponibilidade, Color.web("#BBF7D0"), Color.web("#15803D"));
            lblEntDisponibilidadeAviso.setTextFill(Color.web("#14532D"));
            lblEntDisponibilidadeAviso.setText("ENTREGA CONCLUÍDA — Recebido por: " + p.getRecebidoPor());
        } else {
            EstiloUi.aplicarCartaoDestaque(boxDisponibilidade, EstiloUi.FUNDO_AVISO, Color.web("#F59E0B"));
            lblEntDisponibilidadeAviso.setTextFill(Color.web("#92400E"));
            lblEntDisponibilidadeAviso.setText("Status atual: " + p.getStatus().getDescricao()
                    + " — verifique antes de sair para a entrega.");
        }

        Cliente cliente = sessao.getControleUsuario().buscarClientePorId(p.getClienteId());
        lblEntEmpresa.setText("Empresa: " + sessao.getControleUsuario().buscarNomePorId(p.getEmpresaId()));
        lblEntCliente.setText("Destinatário: " + (cliente == null ? "-" : cliente.getNome()));
        lblEntTelefone.setText("Telefone: " + (cliente == null ? "-" : cliente.getTelefone()));
        lblEntEndereco.setText("Endereço de entrega: " + p.getEnderecoEntrega());
        lblEntDataHora.setText("Previsão: " + p.getDataHorarioResumo());

        ArrayList<String> listaNomesAut = new ArrayList<>();
        ArrayList<String> opcoesReceptor = new ArrayList<>();
        if (cliente != null) {
            opcoesReceptor.add(cliente.getNome() + " (Destinatário)");
            for (PessoaAutorizada pa : cliente.getPessoasAutorizadas()) {
                listaNomesAut.add(pa.toString() + (pa.getTelefone().isBlank() ? "" : " • Tel: " + pa.getTelefone()));
                opcoesReceptor.add(pa.getNome() + (pa.getParentesco().isBlank() ? "" : " (" + pa.getParentesco() + ")"));
            }
        }
        if (listaNomesAut.isEmpty()) {
            listaNomesAut.add("Nenhuma pessoa terceira autorizada — entregar somente ao destinatário.");
        }
        listaAutorizadosEntrega.getItems().setAll(listaNomesAut);
        cbRecebidoPor.getItems().setAll(opcoesReceptor);
        if (!opcoesReceptor.isEmpty()) {
            cbRecebidoPor.getSelectionModel().selectFirst();
        }

        boolean jaEntregue = p.getStatus() == StatusPedido.ENTREGUE;
        btnConfirmarEntrega.setDisable(jaEntregue);
        btnRegistrarInsucesso.setDisable(jaEntregue);
        btnHistoricoEntrega.setDisable(false);
    }

    @FXML
    private void handleConfirmarEntrega() {
        if (pedidoSelecionado == null || entregadorLogado == null) return;
        try {
            sessao.getControlePedido().validarEConcluirEntrega(
                    pedidoSelecionado.getId(),
                    txtCodigoValidacao.getText(),
                    cbRecebidoPor.getValue(),
                    entregadorLogado.getNome()
            );
            lblFeedbackValidacao.setTextFill(EstiloUi.VERDE_SUCESSO);
            lblFeedbackValidacao.setText("Código validado! Entrega concluída com sucesso.");
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Entrega Concluída",
                    "Código validado com sucesso! O pedido " + pedidoSelecionado.getId() + " foi marcado como Entregue.");
            carregarEntregas();
        } catch (CodigoConfirmacaoInvalidoException e) {
            lblFeedbackValidacao.setTextFill(EstiloUi.VERMELHO_ERRO);
            lblFeedbackValidacao.setText(e.getMessage());
            EstiloUi.mostrarAlerta(Alert.AlertType.ERROR, "Código Inválido", e.getMessage());
        } catch (PedidoInvalidoException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Aviso", e.getMessage());
        }
    }

    @FXML
    private void handleRegistrarInsucesso() {
        if (pedidoSelecionado == null || entregadorLogado == null) return;
        try {
            sessao.getControlePedido().registrarTentativaMalsucedida(
                    pedidoSelecionado.getId(),
                    cbMotivoInsucesso.getValue(),
                    txtObsInsucesso.getText(),
                    entregadorLogado.getNome()
            );
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Tentativa Registrada",
                    "Tentativa malsucedida registrada com motivo: " + cbMotivoInsucesso.getValue()
                            + ".\nO histórico e os indicadores da empresa foram atualizados.");
            carregarEntregas();
        } catch (PedidoInvalidoException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Aviso", e.getMessage());
        }
    }

    @FXML
    private void handleVerHistorico() {
        if (pedidoSelecionado != null) {
            EstiloUi.mostrarHistoricoPedido(pedidoSelecionado);
        }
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
        } catch (IOException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.ERROR, "Erro", "Não foi possível voltar para o login.");
        }
    }
}
