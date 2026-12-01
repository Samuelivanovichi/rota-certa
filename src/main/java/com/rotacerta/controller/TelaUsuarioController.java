package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.util.EstiloUi;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

// Tela 02 (Usuario/Cliente): Pedidos ativos, disponibilidade, reagendamento, pessoas autorizadas e historico
public class TelaUsuarioController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private Label lblTituloTopo;
    @FXML private Label lblNomeUsuario;
    @FXML private Button btnAtualizar;
    @FXML private Button btnSair;

    @FXML private HBox boxNotificacoes;
    @FXML private Label lblNotificacaoTitulo;
    @FXML private Label lblNotificacaoResumo;
    @FXML private Button btnVerNotificacoes;

    @FXML private TabPane tabPaneUsuario;
    @FXML private VBox cardListaPedidos;
    @FXML private ListView<Pedido> listaPedidosAtivos;
    @FXML private VBox cardDetalhesPedido;
    @FXML private Label lblDetalheTitulo;
    @FXML private Label lblDetalheStatus;
    @FXML private VBox boxCodigo;
    @FXML private Label lblCodigoConfirmacao;
    @FXML private Label lblDetalheEmpresa;
    @FXML private Label lblDetalheDataHora;
    @FXML private Label lblDetalheEndereco;
    @FXML private Label lblDetalheEntregador;
    @FXML private Label lblDetalheReagendamento;
    @FXML private Button btnDisponivel;
    @FXML private Button btnIndisponivel;
    @FXML private Button btnPendente;
    @FXML private VBox boxReagendamento;
    @FXML private DatePicker dpNovaData;
    @FXML private ComboBox<String> cbNovoHorario;
    @FXML private TextField txtMotivoReagendamento;
    @FXML private Button btnSolicitarReagendamento;
    @FXML private Button btnVerHistoricoPedido;

    @FXML private VBox cardListaAutorizados;
    @FXML private TableView<PessoaAutorizada> tabelaAutorizados;
    @FXML private TableColumn<PessoaAutorizada, String> colAutNome;
    @FXML private TableColumn<PessoaAutorizada, String> colAutParentesco;
    @FXML private TableColumn<PessoaAutorizada, String> colAutDocumento;
    @FXML private TableColumn<PessoaAutorizada, String> colAutTelefone;
    @FXML private VBox cardFormAutorizado;
    @FXML private TextField txtAutNome;
    @FXML private TextField txtAutParentesco;
    @FXML private TextField txtAutDocumento;
    @FXML private TextField txtAutTelefone;
    @FXML private Button btnSalvarAutorizado;
    @FXML private Button btnLimparAutorizado;
    @FXML private Button btnExcluirAutorizado;

    @FXML private TableView<Pedido> tabelaHistorico;
    @FXML private TableColumn<Pedido, String> colHistCodigo;
    @FXML private TableColumn<Pedido, String> colHistDescricao;
    @FXML private TableColumn<Pedido, String> colHistData;
    @FXML private TableColumn<Pedido, String> colHistStatus;
    @FXML private TableColumn<Pedido, String> colHistRecebidoPor;
    @FXML private Button btnDetalhesHistorico;

    private SessaoSistema sessao;
    private Cliente clienteLogado;
    private Pedido pedidoSelecionado;
    private PessoaAutorizada pessoaEmEdicao;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Cliente) {
            clienteLogado = (Cliente) sessao.getUsuarioLogado();
        }
        aplicarVisual();
        configurarComponentes();
        carregarTudo();
    }

    private void aplicarVisual() {
        EstiloUi.aplicarFundo(raizPane, EstiloUi.FUNDO_GERAL, 0);
        EstiloUi.aplicarFundo(barraTopo, EstiloUi.FUNDO_TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeUsuario.setTextFill(Color.web("#CBD5E1"));

        EstiloUi.aplicarCartaoDestaque(boxNotificacoes, EstiloUi.FUNDO_AVISO, Color.web("#F59E0B"));
        lblNotificacaoTitulo.setTextFill(Color.web("#92400E"));
        lblNotificacaoResumo.setTextFill(Color.web("#78350F"));

        EstiloUi.aplicarCartao(cardListaPedidos);
        EstiloUi.aplicarCartao(cardDetalhesPedido);
        EstiloUi.aplicarCartaoDestaque(boxCodigo, EstiloUi.FUNDO_DESTAQUE, EstiloUi.BORDA_AZUL);
        lblCodigoConfirmacao.setTextFill(EstiloUi.AZUL_PRIMARIO);
        EstiloUi.aplicarCartao(cardListaAutorizados);
        EstiloUi.aplicarCartao(cardFormAutorizado);

        EstiloUi.estilizarBotao(btnAtualizar, EstiloUi.CINZA_BOTAO, Color.WHITE);
        EstiloUi.estilizarBotao(btnSair, EstiloUi.VERMELHO_ERRO, Color.WHITE);
        EstiloUi.estilizarBotaoContorno(btnVerNotificacoes, Color.web("#D97706"), Color.web("#92400E"));

        EstiloUi.estilizarBotao(btnDisponivel, EstiloUi.VERDE_SUCESSO, Color.WHITE);
        EstiloUi.estilizarBotao(btnIndisponivel, EstiloUi.LARANJA_ALERTA, Color.WHITE);
        EstiloUi.estilizarBotao(btnPendente, EstiloUi.CINZA_BOTAO, Color.WHITE);
        EstiloUi.estilizarBotao(btnSolicitarReagendamento, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
        EstiloUi.estilizarBotaoContorno(btnVerHistoricoPedido, EstiloUi.BORDA_SUAVE, EstiloUi.TEXTO_ESCURO);

        EstiloUi.estilizarBotao(btnSalvarAutorizado, EstiloUi.VERDE_SUCESSO, Color.WHITE);
        EstiloUi.estilizarBotaoContorno(btnLimparAutorizado, EstiloUi.BORDA_SUAVE, EstiloUi.TEXTO_ESCURO);
        EstiloUi.estilizarBotao(btnExcluirAutorizado, EstiloUi.VERMELHO_ERRO, Color.WHITE);
        EstiloUi.estilizarBotao(btnDetalhesHistorico, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
    }

    private void configurarComponentes() {
        cbNovoHorario.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        cbNovoHorario.getSelectionModel().select("14:00 - 18:00");
        dpNovaData.setValue(LocalDate.now().plusDays(1));

        listaPedidosAtivos.setCellFactory(list -> new ListCell<Pedido>() {
            @Override
            protected void updateItem(Pedido item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    VBox celula = new VBox(3);
                    Label titulo = new Label(item.getDescricao());
                    titulo.setFont(Font.font("System", FontWeight.BOLD, 13));
                    Label sub = new Label("Código: " + item.getCodigoConfirmacao() + " • " + item.getDataHorarioResumo());
                    sub.setTextFill(EstiloUi.TEXTO_SUAVE);
                    Label badge = new Label();
                    EstiloUi.estilizarBadgeStatus(badge, item.getStatus());
                    celula.getChildren().addAll(titulo, sub, badge);
                    setGraphic(celula);
                }
            }
        });

        listaPedidosAtivos.getSelectionModel().selectedItemProperty().addListener((obs, antigo, novo) -> {
            pedidoSelecionado = novo;
            exibirDetalhesPedido(novo);
        });

        colAutNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNome()));
        colAutParentesco.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getParentesco()));
        colAutDocumento.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDocumento()));
        colAutTelefone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelefone()));

        tabelaAutorizados.getSelectionModel().selectedItemProperty().addListener((obs, antigo, nova) -> {
            if (nova != null) {
                pessoaEmEdicao = nova;
                txtAutNome.setText(nova.getNome());
                txtAutParentesco.setText(nova.getParentesco());
                txtAutDocumento.setText(nova.getDocumento());
                txtAutTelefone.setText(nova.getTelefone());
            }
        });

        colHistCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigoConfirmacao()));
        colHistDescricao.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescricao()));
        colHistData.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDataHorarioResumo()));
        colHistStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDescricao()));
        colHistStatus.setCellFactory(col -> new TableCell<Pedido, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label();
                    EstiloUi.estilizarBadgeStatus(badge, getTableRow().getItem().getStatus());
                    setGraphic(badge);
                    setText(null);
                }
            }
        });
        colHistRecebidoPor.setCellValueFactory(c -> {
            Pedido p = c.getValue();
            if (!p.getRecebidoPor().isBlank()) {
                return new SimpleStringProperty("Recebido por: " + p.getRecebidoPor());
            }
            if (!p.getMotivosInsucesso().isEmpty()) {
                return new SimpleStringProperty("Tentativas falhas: " + p.getMotivosInsucesso().size());
            }
            if (p.isFoiReagendado()) {
                return new SimpleStringProperty("Entrega reagendada");
            }
            return new SimpleStringProperty("-");
        });
    }

    private void carregarTudo() {
        if (clienteLogado == null) {
            return;
        }
        lblNomeUsuario.setText(clienteLogado.getNome() + " • " + clienteLogado.getEndereco());

        // Notificacoes e lembretes
        ArrayList<String> notificacoes = sessao.getControlePedido().gerarNotificacoesCliente(clienteLogado.getId());
        if (notificacoes.isEmpty()) {
            lblNotificacaoResumo.setText("Tudo certo! Você não tem confirmações pendentes agora.");
        } else {
            lblNotificacaoResumo.setText(notificacoes.get(0)
                    + (notificacoes.size() > 1 ? " (+" + (notificacoes.size() - 1) + " lembrete(s))" : ""));
        }

        // Pedidos ativos e historico
        String idAnterior = pedidoSelecionado != null ? pedidoSelecionado.getId() : null;
        ArrayList<Pedido> todosCliente = sessao.getControlePedido().listarPorCliente(clienteLogado.getId());
        ArrayList<Pedido> ativos = new ArrayList<>();
        ArrayList<Pedido> historico = new ArrayList<>();

        for (Pedido p : todosCliente) {
            if (p.getStatus() != StatusPedido.ENTREGUE) {
                ativos.add(p);
            }
            if (p.getStatus() == StatusPedido.ENTREGUE
                    || p.getStatus() == StatusPedido.NAO_REALIZADO
                    || p.isFoiReagendado()
                    || !p.getMotivosInsucesso().isEmpty()) {
                historico.add(p);
            }
        }

        listaPedidosAtivos.getItems().setAll(ativos);
        tabelaHistorico.getItems().setAll(historico);

        Pedido paraSelecionar = null;
        if (idAnterior != null) {
            for (Pedido p : ativos) {
                if (p.getId().equals(idAnterior)) {
                    paraSelecionar = p;
                    break;
                }
            }
        }
        if (paraSelecionar == null && !ativos.isEmpty()) {
            paraSelecionar = ativos.get(0);
        }
        if (paraSelecionar != null) {
            listaPedidosAtivos.getSelectionModel().select(paraSelecionar);
            exibirDetalhesPedido(paraSelecionar);
        } else {
            pedidoSelecionado = null;
            exibirDetalhesPedido(null);
        }

        // Pessoas autorizadas
        tabelaAutorizados.getItems().setAll(clienteLogado.getPessoasAutorizadas());
    }

    private void exibirDetalhesPedido(Pedido p) {
        boolean temPedido = p != null;
        btnDisponivel.setDisable(!temPedido);
        btnIndisponivel.setDisable(!temPedido);
        btnPendente.setDisable(!temPedido);
        btnSolicitarReagendamento.setDisable(!temPedido);
        btnVerHistoricoPedido.setDisable(!temPedido);

        if (!temPedido) {
            lblDetalheTitulo.setText("Nenhum pedido ativo selecionado");
            lblDetalheStatus.setText("-");
            lblCodigoConfirmacao.setText("---");
            lblDetalheEmpresa.setText("Empresa: -");
            lblDetalheDataHora.setText("Previsão de entrega: -");
            lblDetalheEndereco.setText("Endereço: -");
            lblDetalheEntregador.setText("Entregador atribuído: -");
            lblDetalheReagendamento.setText("");
            return;
        }

        lblDetalheTitulo.setText(p.getId() + " — " + p.getDescricao());
        EstiloUi.estilizarBadgeStatus(lblDetalheStatus, p.getStatus());
        lblCodigoConfirmacao.setText(p.getCodigoConfirmacao());
        lblDetalheEmpresa.setText("Empresa remetente: " + sessao.getControleUsuario().buscarNomePorId(p.getEmpresaId()));
        lblDetalheDataHora.setText("Previsão de entrega: " + p.getDataHorarioResumo());
        lblDetalheEndereco.setText("Endereço de entrega: " + p.getEnderecoEntrega());
        lblDetalheEntregador.setText("Entregador responsável: " + sessao.getControleUsuario().buscarNomePorId(p.getEntregadorId()));

        if (p.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO && !p.getSugestaoReagendamentoResumo().isBlank()) {
            lblDetalheReagendamento.setText("Reagendamento solicitado para: " + p.getSugestaoReagendamentoResumo()
                    + (p.getMotivoReagendamento().isBlank() ? "" : " • Motivo: " + p.getMotivoReagendamento()));
            lblDetalheReagendamento.setTextFill(Color.web("#6B21A8"));
        } else if (!p.getMotivosInsucesso().isEmpty()) {
            String ultimo = p.getMotivosInsucesso().get(p.getMotivosInsucesso().size() - 1);
            lblDetalheReagendamento.setText("Última tentativa malsucedida: " + ultimo
                    + " — você pode solicitar um novo agendamento abaixo.");
            lblDetalheReagendamento.setTextFill(EstiloUi.VERMELHO_ERRO);
        } else {
            lblDetalheReagendamento.setText("");
        }
    }

    @FXML
    private void handleVerNotificacoes() {
        if (clienteLogado == null) return;
        ArrayList<String> avisos = sessao.getControlePedido().gerarNotificacoesCliente(clienteLogado.getId());
        if (avisos.isEmpty()) {
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Lembretes", "Você não possui notificações pendentes.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String aviso : avisos) {
            sb.append("• ").append(aviso).append("\n\n");
        }
        EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Lembretes e Notificações", sb.toString());
    }

    @FXML
    private void handleConfirmarDisponivel() {
        if (pedidoSelecionado == null) return;
        try {
            sessao.getControlePedido().marcarDisponivel(pedidoSelecionado.getId());
            carregarTudo();
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Disponibilidade Confirmada",
                    "Sua presença foi confirmada! Tenha em mãos o código " + pedidoSelecionado.getCodigoConfirmacao()
                            + " para informar ao entregador.");
        } catch (PedidoInvalidoException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Aviso", e.getMessage());
        }
    }

    @FXML
    private void handleMarcarIndisponivel() {
        if (pedidoSelecionado == null) return;
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Informar Indisponibilidade");
        dialog.setHeaderText("Você não estará disponível na data prevista (" + pedidoSelecionado.getDataHorarioResumo() + ")");
        dialog.setContentText("Motivo (opcional):");

        Optional<String> resposta = dialog.showAndWait();
        if (resposta.isPresent()) {
            try {
                sessao.getControlePedido().marcarIndisponivel(pedidoSelecionado.getId(), resposta.get());
                carregarTudo();
                EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Indisponibilidade Registrada",
                        "A empresa foi avisada. Se desejar, escolha uma nova data e horário logo abaixo para solicitar reagendamento.");
            } catch (PedidoInvalidoException e) {
                EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Aviso", e.getMessage());
            }
        }
    }

    @FXML
    private void handleMarcarPendente() {
        if (pedidoSelecionado == null) return;
        try {
            sessao.getControlePedido().marcarIndefinido(pedidoSelecionado.getId());
            carregarTudo();
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Status Atualizado",
                    "Pedido marcado como Pendente. Assim que souber sua disponibilidade, volte e confirme.");
        } catch (PedidoInvalidoException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Aviso", e.getMessage());
        }
    }

    @FXML
    private void handleSolicitarReagendamento() {
        if (pedidoSelecionado == null) return;
        try {
            sessao.getControlePedido().solicitarReagendamento(
                    pedidoSelecionado.getId(),
                    dpNovaData.getValue(),
                    cbNovoHorario.getValue(),
                    txtMotivoReagendamento.getText()
            );
            txtMotivoReagendamento.clear();
            carregarTudo();
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Reagendamento Solicitado",
                    "Sua solicitação de nova data/horário foi enviada para a empresa aprovar.");
        } catch (PedidoInvalidoException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Reagendamento", e.getMessage());
        }
    }

    @FXML
    private void handleVerHistoricoPedido() {
        if (pedidoSelecionado != null) {
            EstiloUi.mostrarHistoricoPedido(pedidoSelecionado);
        }
    }

    @FXML
    private void handleSalvarAutorizado() {
        if (clienteLogado == null) return;
        try {
            if (pessoaEmEdicao == null) {
                sessao.getControleUsuario().adicionarPessoaAutorizada(
                        clienteLogado.getId(),
                        txtAutNome.getText(),
                        txtAutParentesco.getText(),
                        txtAutDocumento.getText(),
                        txtAutTelefone.getText()
                );
            } else {
                sessao.getControleUsuario().editarPessoaAutorizada(
                        clienteLogado.getId(),
                        pessoaEmEdicao.getId(),
                        txtAutNome.getText(),
                        txtAutParentesco.getText(),
                        txtAutDocumento.getText(),
                        txtAutTelefone.getText()
                );
            }
            handleLimparAutorizado();
            carregarTudo();
        } catch (IllegalArgumentException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Pessoa Autorizada", e.getMessage());
        }
    }

    @FXML
    private void handleLimparAutorizado() {
        pessoaEmEdicao = null;
        txtAutNome.clear();
        txtAutParentesco.clear();
        txtAutDocumento.clear();
        txtAutTelefone.clear();
        tabelaAutorizados.getSelectionModel().clearSelection();
    }

    @FXML
    private void handleExcluirAutorizado() {
        if (clienteLogado == null) return;
        PessoaAutorizada selecionada = tabelaAutorizados.getSelectionModel().getSelectedItem();
        if (selecionada == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Excluir", "Selecione uma pessoa autorizada na tabela.");
            return;
        }
        sessao.getControleUsuario().removerPessoaAutorizada(clienteLogado.getId(), selecionada.getId());
        handleLimparAutorizado();
        carregarTudo();
    }

    @FXML
    private void handleDetalhesHistorico() {
        Pedido selecionado = tabelaHistorico.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Histórico", "Selecione um pedido na tabela de histórico.");
            return;
        }
        EstiloUi.mostrarHistoricoPedido(selecionado);
    }

    @FXML
    private void handleAtualizar() {
        carregarTudo();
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
