package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.util.EstiloUi;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

public class TelaEmpresaPedidosController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private VBox cardLista;
    @FXML private Label lblTituloTopo, lblNomeEmpresa, lblContagem;
    @FXML private Button btnNavPedidos, btnNavIndicadores, btnCadastros, btnSair, btnNovoPedido, btnAprovarReag, btnEnviarRota, btnReatribuir;
    @FXML private TextField txtBusca;
    @FXML private ComboBox<String> cbFiltroStatus;
    @FXML private TableView<Pedido> tabelaPedidos;
    @FXML private TableColumn<Pedido, String> colCod, colDesc, colCli, colData, colEnt, colStatus, colObs;

    private SessaoSistema sessao;
    private Empresa empresaLogada;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Empresa) {
            empresaLogada = (Empresa) sessao.getUsuarioLogado();
        }

        EstiloUi.fundo(raizPane, EstiloUi.FUNDO, 0);
        EstiloUi.fundo(barraTopo, EstiloUi.TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeEmpresa.setTextFill(Color.web("#CBD5E1"));
        EstiloUi.cartao(cardLista);

        EstiloUi.botao(btnNavPedidos, EstiloUi.AZUL);
        EstiloUi.botao(btnNavIndicadores, EstiloUi.CINZA);
        EstiloUi.botao(btnCadastros, EstiloUi.CINZA);
        EstiloUi.botao(btnSair, EstiloUi.VERMELHO);
        EstiloUi.botao(btnNovoPedido, EstiloUi.VERDE);
        EstiloUi.botao(btnAprovarReag, EstiloUi.AZUL);
        EstiloUi.botao(btnEnviarRota, EstiloUi.VERDE);
        EstiloUi.botao(btnReatribuir, EstiloUi.LARANJA);

        if (empresaLogada != null) {
            lblNomeEmpresa.setText(empresaLogada.getNome() + " - " + empresaLogada.getEndereco());
        }

        cbFiltroStatus.getItems().add("Todos os status");
        for (StatusPedido status : StatusPedido.values()) {
            cbFiltroStatus.getItems().add(status.getDescricao());
        }
        cbFiltroStatus.getSelectionModel().selectFirst();
        cbFiltroStatus.valueProperty().addListener((obs, antigo, novo) -> atualizarTabela());
        txtBusca.textProperty().addListener((obs, antigo, novo) -> atualizarTabela());

        configurarTabela();
        atualizarTabela();
    }

    private void configurarTabela() {
        colCod.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getCodigoConfirmacao()));
        colDesc.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getDescricao()));
        colCli.setCellValueFactory(celula -> new SimpleStringProperty(sessao.getControleUsuario().buscarNomePorId(celula.getValue().getClienteId())));
        colData.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getDataHorarioResumo()));
        colEnt.setCellValueFactory(celula -> new SimpleStringProperty(sessao.getControleUsuario().buscarNomePorId(celula.getValue().getEntregadorId())));
        colStatus.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getStatus().getDescricao()));

        colStatus.setCellFactory(coluna -> new TableCell<Pedido, String>() {
            @Override
            protected void updateItem(String item, boolean vazio) {
                super.updateItem(item, vazio);
                if (vazio || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label();
                EstiloUi.badgeStatus(badge, getTableRow().getItem().getStatus());
                setGraphic(badge);
            }
        });

        colObs.setCellValueFactory(celula -> {
            Pedido pedido = celula.getValue();
            if (!pedido.getSugestaoReagendamentoResumo().isBlank()) return new SimpleStringProperty("Pedido: " + pedido.getSugestaoReagendamentoResumo());
            if (!pedido.getMotivosInsucesso().isEmpty()) {
                return new SimpleStringProperty("Falha: " + pedido.getMotivosInsucesso().get(pedido.getMotivosInsucesso().size() - 1));
            }
            return new SimpleStringProperty(pedido.getRecebidoPor().isBlank() ? "-" : "Recebido: " + pedido.getRecebidoPor());
        });

        tabelaPedidos.getSelectionModel().selectedItemProperty().addListener((obs, antigo, pedido) -> atualizarBotoes(pedido));
    }

    private void atualizarBotoes(Pedido pedido) {
        boolean travado = (pedido == null || pedido.getStatus() == StatusPedido.ENTREGUE);
        btnAprovarReag.setDisable(travado);
        btnEnviarRota.setDisable(travado);
        btnReatribuir.setDisable(travado);
    }

    private void atualizarTabela() {
        if (empresaLogada == null) return;
        ArrayList<Pedido> todos = sessao.getControlePedido().listarPorEmpresa(empresaLogada.getId());
        String filtro = cbFiltroStatus.getValue();
        String busca = txtBusca.getText() == null ? "" : txtBusca.getText().trim().toLowerCase();

        ArrayList<Pedido> filtrados = new ArrayList<>();
        for (Pedido pedido : todos) {
            if (!"Todos os status".equals(filtro) && !pedido.getStatus().getDescricao().equals(filtro)) continue;
            String nomeCliente = sessao.getControleUsuario().buscarNomePorId(pedido.getClienteId()).toLowerCase();
            if (!busca.isBlank() && !pedido.getCodigoConfirmacao().toLowerCase().contains(busca)
                    && !pedido.getDescricao().toLowerCase().contains(busca) && !nomeCliente.contains(busca)) {
                continue;
            }
            filtrados.add(pedido);
        }
        tabelaPedidos.getItems().setAll(filtrados);
        lblContagem.setText(filtrados.size() + " de " + todos.size() + " pedido(s)");
        atualizarBotoes(tabelaPedidos.getSelectionModel().getSelectedItem());
    }

    private StringConverter<Entregador> formatadorEntregador() {
        return new StringConverter<Entregador>() {
            @Override
            public String toString(Entregador entregador) {
                if (entregador == null) return "";
                int ativas = sessao.getControlePedido().contarAtivas(entregador.getId());
                return entregador.getNome() + " (" + ativas + "/" + entregador.getLimiteEntregas() + ")";
            }

            @Override
            public Entregador fromString(String texto) {
                return null;
            }
        };
    }

    @FXML
    private void handleNovoPedido() {
        if (empresaLogada == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Cadastrar Pedido");
        dialog.setHeaderText("Preencha os dados da nova entrega");
        ButtonType btnCadastrar = new ButtonType("Cadastrar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnCadastrar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));

        TextField campoDescricao = new TextField();
        campoDescricao.setPromptText("Ex: Caixa de Papel A4");
        campoDescricao.setPrefWidth(280);

        ComboBox<Cliente> comboCliente = new ComboBox<>();
        comboCliente.getItems().setAll(sessao.getControleUsuario().listarClientes());
        comboCliente.setMaxWidth(Double.MAX_VALUE);

        TextField campoLocal = new TextField();
        campoLocal.setPromptText("Endereço de entrega");
        comboCliente.valueProperty().addListener((obs, antigo, cliente) -> {
            if (cliente != null) campoLocal.setText(cliente.getEndereco());
        });
        if (!comboCliente.getItems().isEmpty()) comboCliente.getSelectionModel().selectFirst();

        ComboBox<Entregador> comboEntregador = new ComboBox<>();
        comboEntregador.setConverter(formatadorEntregador());
        comboEntregador.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        comboEntregador.setMaxWidth(Double.MAX_VALUE);
        if (!comboEntregador.getItems().isEmpty()) comboEntregador.getSelectionModel().selectFirst();

        DatePicker campoData = new DatePicker(LocalDate.now());
        ComboBox<String> comboHorario = new ComboBox<>();
        comboHorario.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        comboHorario.getSelectionModel().select("14:00 - 18:00");

        grid.add(new Label("Nome do pedido:"), 0, 0);
        grid.add(campoDescricao, 1, 0);
        grid.add(new Label("Cliente:"), 0, 1);
        grid.add(comboCliente, 1, 1);
        grid.add(new Label("Local de entrega:"), 0, 2);
        grid.add(campoLocal, 1, 2);
        grid.add(new Label("Entregador:"), 0, 3);
        grid.add(comboEntregador, 1, 3);
        grid.add(new Label("Data prevista:"), 0, 4);
        grid.add(campoData, 1, 4);
        grid.add(new Label("Horário:"), 0, 5);
        grid.add(comboHorario, 1, 5);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> resposta = dialog.showAndWait();
        if (resposta.isPresent() && resposta.get() == btnCadastrar) {
            try {
                Cliente cliente = comboCliente.getValue();
                Pedido novoPedido = sessao.getControlePedido().cadastrarPedido(
                        campoDescricao.getText(), empresaLogada.getId(), cliente == null ? null : cliente.getId(),
                        comboEntregador.getValue(), campoLocal.getText(), campoData.getValue(),
                        comboHorario.getValue(), empresaLogada.getNome());
                atualizarTabela();
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Pedido Cadastrado",
                        "Código gerado: " + novoPedido.getCodigoConfirmacao() + "\nStatus: " + novoPedido.getStatus().getDescricao());
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Limite / Cadastro", erro.getMessage());
            }
        }
    }

    @FXML
    private void handleAprovarReagendamento() {
        Pedido pedido = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (pedido == null) return;
        if (pedido.getStatus() == StatusPedido.ENTREGUE) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Pedido Entregue", "Este pedido já foi entregue e não pode ser reagendado.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Aprovar Reagendamento");
        ButtonType btnConfirmar = new ButtonType("Confirmar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnConfirmar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));

        DatePicker campoData = new DatePicker(pedido.getDataSugerida() != null ? pedido.getDataSugerida() : LocalDate.now().plusDays(1));
        ComboBox<String> comboHorario = new ComboBox<>();
        comboHorario.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        comboHorario.setValue(pedido.getHorarioSugerido().isBlank() ? pedido.getHorarioPrevisto() : pedido.getHorarioSugerido());

        grid.add(new Label("Nova data:"), 0, 0);
        grid.add(campoData, 1, 0);
        grid.add(new Label("Horário:"), 0, 1);
        grid.add(comboHorario, 1, 1);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> resposta = dialog.showAndWait();
        if (resposta.isPresent() && resposta.get() == btnConfirmar) {
            try {
                sessao.getControlePedido().aprovarReagendamento(pedido.getId(), campoData.getValue(), comboHorario.getValue());
                atualizarTabela();
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Reagendamento", erro.getMessage());
            }
        }
    }

    @FXML
    private void handleEnviarRota() {
        Pedido pedido = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (pedido == null) return;
        try {
            sessao.getControlePedido().enviarParaTentativa(pedido.getId());
            atualizarTabela();
        } catch (Exception erro) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Envio", erro.getMessage());
        }
    }

    @FXML
    private void handleReatribuir() {
        Pedido pedido = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (pedido == null) return;
        if (pedido.getStatus() == StatusPedido.ENTREGUE) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Pedido Entregue", "Este pedido já foi entregue e não pode ser reatribuído.");
            return;
        }
        if (pedido.isEntregadorAceitou() && !pedido.isLiberouTroca()) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Reatribuição Bloqueada",
                    "O entregador atual já confirmou que fará esta entrega.\nSó é possível reatribuir se ele informar na tela de entregas que não poderá fazer ou liberar a entrega.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reatribuir Entregador");
        ButtonType btnSalvar = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvar, ButtonType.CANCEL);

        ComboBox<Entregador> comboEntregador = new ComboBox<>();
        comboEntregador.setConverter(formatadorEntregador());
        comboEntregador.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        if (!comboEntregador.getItems().isEmpty()) comboEntregador.getSelectionModel().selectFirst();
        dialog.getDialogPane().setContent(new VBox(8, new Label("Escolha o novo entregador:"), comboEntregador));

        Optional<ButtonType> resposta = dialog.showAndWait();
        if (resposta.isPresent() && resposta.get() == btnSalvar && comboEntregador.getValue() != null) {
            try {
                sessao.getControlePedido().reatribuirEntregador(pedido.getId(), comboEntregador.getValue());
                atualizarTabela();
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Reatribuir Entregador", erro.getMessage());
            }
        }
    }

    @FXML
    private void handleGerenciarCadastros() {
        abrirModalCadastros(sessao, () -> atualizarTabela());
    }

    public static void abrirModalCadastros(SessaoSistema sessao, Runnable aoAtualizar) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Clientes e Entregadores");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TabPane abas = new TabPane();
        abas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        abas.setPrefSize(520, 340);

        ListView<Cliente> listaClientes = new ListView<>();
        listaClientes.getItems().setAll(sessao.getControleUsuario().listarClientes());
        TextField nomeCliente = new TextField();
        TextField emailCliente = new TextField();
        TextField enderecoCliente = new TextField();
        nomeCliente.setPromptText("Nome");
        emailCliente.setPromptText("E-mail (senha: 123)");
        enderecoCliente.setPromptText("Endereço");
        Button btnAddCliente = new Button("Adicionar Cliente");
        btnAddCliente.setOnAction(evento -> {
            try {
                sessao.getControleUsuario().cadastrarUsuario(
                        PerfilUsuario.USUARIO, nomeCliente.getText(), "", "", emailCliente.getText(), "123", enderecoCliente.getText());
                nomeCliente.clear();
                emailCliente.clear();
                enderecoCliente.clear();
                listaClientes.getItems().setAll(sessao.getControleUsuario().listarClientes());
                if (aoAtualizar != null) aoAtualizar.run();
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Cliente", erro.getMessage());
            }
        });
        abas.getTabs().add(new Tab("Clientes", new VBox(6, listaClientes, nomeCliente, emailCliente, enderecoCliente, btnAddCliente)));

        ListView<Entregador> listaEntregadores = new ListView<>();
        listaEntregadores.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        TextField nomeEntregador = new TextField();
        TextField emailEntregador = new TextField();
        TextField veiculoEntregador = new TextField();
        TextField limiteEntregador = new TextField("3");
        nomeEntregador.setPromptText("Nome");
        emailEntregador.setPromptText("E-mail (senha: 123)");
        veiculoEntregador.setPromptText("Veículo");
        limiteEntregador.setPromptText("Limite máximo de entregas");
        Button btnAddEntregador = new Button("Adicionar Entregador");
        btnAddEntregador.setOnAction(evento -> {
            try {
                Entregador novo = (Entregador) sessao.getControleUsuario().cadastrarUsuario(
                        PerfilUsuario.ENTREGADOR, nomeEntregador.getText(), "", "", emailEntregador.getText(), "123", veiculoEntregador.getText());
                try {
                    novo.setLimiteEntregas(Integer.parseInt(limiteEntregador.getText().trim()));
                    sessao.getControleUsuario().salvar();
                } catch (NumberFormatException ignored) {
                }
                nomeEntregador.clear();
                emailEntregador.clear();
                veiculoEntregador.clear();
                limiteEntregador.setText("3");
                listaEntregadores.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
                if (aoAtualizar != null) aoAtualizar.run();
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Entregador", erro.getMessage());
            }
        });
        abas.getTabs().add(new Tab("Entregadores", new VBox(6, listaEntregadores, nomeEntregador, emailEntregador,
                new HBox(6, veiculoEntregador, limiteEntregador), btnAddEntregador)));

        dialog.getDialogPane().setContent(abas);
        dialog.showAndWait();
    }

    @FXML
    private void handleVerHistorico() {
        EstiloUi.mostrarHistorico(tabelaPedidos.getSelectionModel().getSelectedItem(), true);
    }

    @FXML
    private void handleAbrirIndicadores() {
        try {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaIndicadores.fxml");
        } catch (IOException ignored) {
        }
    }

    @FXML
    private void handleSair() {
        sessao.encerrarSessao();
        try {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaLoginCadastro.fxml");
        } catch (IOException ignored) {
        }
    }
}
