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

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

// Tela 03 (Empresa - Pedidos): Registro de pedidos, acompanhamento de status e acoes rapidas
public class TelaEmpresaPedidosController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private VBox cardCadastro, cardLista;
    @FXML private Label lblTituloTopo, lblNomeEmpresa, lblContagem;
    @FXML private Button btnNavPedidos, btnNavIndicadores, btnCadastros, btnSair, btnCadastrarPedido, btnAprovarReag, btnEnviarRota, btnReatribuir;
    @FXML private TextField txtDescricao, txtEndereco, txtBusca;
    @FXML private ComboBox<Cliente> cbCliente;
    @FXML private ComboBox<Entregador> cbEntregador;
    @FXML private DatePicker dpData;
    @FXML private ComboBox<String> cbHorario, cbFiltroStatus;
    @FXML private TableView<Pedido> tabelaPedidos;
    @FXML private TableColumn<Pedido, String> colCod, colDesc, colCli, colData, colEnt, colStatus, colObs;

    private SessaoSistema sessao;
    private Empresa empresa;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Empresa) empresa = (Empresa) sessao.getUsuarioLogado();

        EstiloUi.fundo(raizPane, EstiloUi.FUNDO, 0);
        EstiloUi.fundo(barraTopo, EstiloUi.TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeEmpresa.setTextFill(Color.web("#CBD5E1"));
        EstiloUi.cartao(cardCadastro);
        EstiloUi.cartao(cardLista);

        EstiloUi.botao(btnNavPedidos, EstiloUi.AZUL);
        EstiloUi.botao(btnNavIndicadores, EstiloUi.CINZA);
        EstiloUi.botao(btnCadastros, EstiloUi.CINZA);
        EstiloUi.botao(btnSair, EstiloUi.VERMELHO);
        EstiloUi.botao(btnCadastrarPedido, EstiloUi.VERDE);
        EstiloUi.botao(btnAprovarReag, EstiloUi.AZUL);
        EstiloUi.botao(btnEnviarRota, EstiloUi.VERDE);
        EstiloUi.botao(btnReatribuir, EstiloUi.LARANJA);

        if (empresa != null) lblNomeEmpresa.setText(empresa.getNome() + " • " + empresa.getEndereco());
        dpData.setValue(LocalDate.now());
        cbHorario.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        cbHorario.getSelectionModel().select("14:00 - 18:00");
        cbCliente.valueProperty().addListener((o, a, c) -> { if (c != null) txtEndereco.setText(c.getEndereco()); });

        cbFiltroStatus.getItems().add("Todos os status");
        for (StatusPedido st : StatusPedido.values()) cbFiltroStatus.getItems().add(st.getDescricao());
        cbFiltroStatus.getSelectionModel().selectFirst();
        cbFiltroStatus.valueProperty().addListener((o, a, b) -> atualizarTabela());
        txtBusca.textProperty().addListener((o, a, b) -> atualizarTabela());

        configurarTabela();
        carregarCombos();
        atualizarTabela();
    }

    private void configurarTabela() {
        colCod.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigoConfirmacao()));
        colDesc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescricao()));
        colCli.setCellValueFactory(c -> new SimpleStringProperty(sessao.getControleUsuario().buscarNomePorId(c.getValue().getClienteId())));
        colData.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDataHorarioResumo()));
        colEnt.setCellValueFactory(c -> new SimpleStringProperty(sessao.getControleUsuario().buscarNomePorId(c.getValue().getEntregadorId())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDescricao()));
        colStatus.setCellFactory(col -> new TableCell<Pedido, String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) { setGraphic(null); return; }
                Label badge = new Label();
                EstiloUi.badgeStatus(badge, getTableRow().getItem().getStatus());
                setGraphic(badge);
            }
        });
        colObs.setCellValueFactory(c -> {
            Pedido p = c.getValue();
            if (!p.getSugestaoReagendamentoResumo().isBlank()) return new SimpleStringProperty("Pedido: " + p.getSugestaoReagendamentoResumo());
            if (!p.getMotivosInsucesso().isEmpty()) return new SimpleStringProperty("Falha: " + p.getMotivosInsucesso().get(p.getMotivosInsucesso().size() - 1));
            return new SimpleStringProperty(p.getRecebidoPor().isBlank() ? "-" : "Recebido: " + p.getRecebidoPor());
        });
    }

    private void carregarCombos() {
        cbCliente.getItems().setAll(sessao.getControleUsuario().listarClientes());
        cbEntregador.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        if (!cbCliente.getItems().isEmpty()) cbCliente.getSelectionModel().selectFirst();
        if (!cbEntregador.getItems().isEmpty()) cbEntregador.getSelectionModel().selectFirst();
    }

    private void atualizarTabela() {
        if (empresa == null) return;
        ArrayList<Pedido> todos = sessao.getControlePedido().listarPorEmpresa(empresa.getId());
        String filtro = cbFiltroStatus.getValue();
        String busca = txtBusca.getText() == null ? "" : txtBusca.getText().trim().toLowerCase();
        ArrayList<Pedido> filtrados = new ArrayList<>();
        for (Pedido p : todos) {
            if (!"Todos os status".equals(filtro) && !p.getStatus().getDescricao().equals(filtro)) continue;
            String cli = sessao.getControleUsuario().buscarNomePorId(p.getClienteId()).toLowerCase();
            if (!busca.isBlank() && !p.getCodigoConfirmacao().toLowerCase().contains(busca)
                    && !p.getDescricao().toLowerCase().contains(busca) && !cli.contains(busca)) continue;
            filtrados.add(p);
        }
        tabelaPedidos.getItems().setAll(filtrados);
        lblContagem.setText(filtrados.size() + " de " + todos.size() + " pedido(s)");
    }

    @FXML
    private void handleCadastrarPedido() {
        try {
            Cliente cli = cbCliente.getValue();
            Entregador ent = cbEntregador.getValue();
            Pedido p = sessao.getControlePedido().cadastrarPedido(
                    txtDescricao.getText(), empresa.getId(), cli == null ? null : cli.getId(),
                    ent == null ? null : ent.getId(), txtEndereco.getText(),
                    dpData.getValue(), cbHorario.getValue(), empresa.getNome());
            txtDescricao.clear();
            atualizarTabela();
            EstiloUi.alerta(Alert.AlertType.INFORMATION, "Pedido Cadastrado",
                    "Código gerado: " + p.getCodigoConfirmacao() + "\nStatus: " + p.getStatus().getDescricao());
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Cadastro", e.getMessage());
        }
    }

    @FXML
    private void handleAprovarReagendamento() {
        Pedido p = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (p == null) return;
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Aprovar Reagendamento");
        ButtonType ok = new ButtonType("Confirmar", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8); g.setPadding(new Insets(12));
        DatePicker dp = new DatePicker(p.getDataSugerida() != null ? p.getDataSugerida() : LocalDate.now().plusDays(1));
        ComboBox<String> cb = new ComboBox<>();
        cb.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        cb.setValue(p.getHorarioSugerido().isBlank() ? p.getHorarioPrevisto() : p.getHorarioSugerido());
        g.add(new Label("Nova data:"), 0, 0); g.add(dp, 1, 0);
        g.add(new Label("Horário:"), 0, 1); g.add(cb, 1, 1);
        d.getDialogPane().setContent(g);

        Optional<ButtonType> r = d.showAndWait();
        if (r.isPresent() && r.get() == ok) {
            sessao.getControlePedido().aprovarReagendamento(p.getId(), dp.getValue(), cb.getValue());
            atualizarTabela();
        }
    }

    @FXML
    private void handleEnviarRota() {
        Pedido p = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (p == null) return;
        try {
            sessao.getControlePedido().enviarParaTentativa(p.getId());
            atualizarTabela();
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Envio", e.getMessage());
        }
    }

    @FXML
    private void handleReatribuir() {
        Pedido p = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (p == null) return;
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Reatribuir Entregador");
        ButtonType ok = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
        ComboBox<Entregador> cb = new ComboBox<>();
        cb.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        if (!cb.getItems().isEmpty()) cb.getSelectionModel().selectFirst();
        d.getDialogPane().setContent(new VBox(8, new Label("Escolha o entregador:"), cb));
        Optional<ButtonType> r = d.showAndWait();
        if (r.isPresent() && r.get() == ok && cb.getValue() != null) {
            sessao.getControlePedido().reatribuirEntregador(p.getId(), cb.getValue().getId(), cb.getValue().getNome());
            atualizarTabela();
        }
    }

    @FXML
    private void handleGerenciarCadastros() {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Clientes e Entregadores");
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setPrefSize(520, 320);

        ListView<Cliente> lvCli = new ListView<>();
        lvCli.getItems().setAll(sessao.getControleUsuario().listarClientes());
        TextField cNome = new TextField(), cEmail = new TextField(), cEnd = new TextField();
        cNome.setPromptText("Nome"); cEmail.setPromptText("E-mail (senha: 123)"); cEnd.setPromptText("Endereço");
        Button bCli = new Button("Adicionar Cliente");
        bCli.setOnAction(e -> {
            try {
                sessao.getControleUsuario().cadastrarUsuario(PerfilUsuario.USUARIO, cNome.getText(), "", "", cEmail.getText(), "123", cEnd.getText());
                lvCli.getItems().setAll(sessao.getControleUsuario().listarClientes());
                carregarCombos();
            } catch (Exception ex) { EstiloUi.alerta(Alert.AlertType.WARNING, "Cliente", ex.getMessage()); }
        });
        tabs.getTabs().add(new Tab("Clientes", new VBox(6, lvCli, cNome, cEmail, cEnd, bCli)));

        ListView<Entregador> lvEnt = new ListView<>();
        lvEnt.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        TextField eNome = new TextField(), eEmail = new TextField(), eVeic = new TextField();
        eNome.setPromptText("Nome"); eEmail.setPromptText("E-mail (senha: 123)"); eVeic.setPromptText("Veículo");
        Button bEnt = new Button("Adicionar Entregador");
        bEnt.setOnAction(e -> {
            try {
                sessao.getControleUsuario().cadastrarUsuario(PerfilUsuario.ENTREGADOR, eNome.getText(), "", "", eEmail.getText(), "123", eVeic.getText());
                lvEnt.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
                carregarCombos();
            } catch (Exception ex) { EstiloUi.alerta(Alert.AlertType.WARNING, "Entregador", ex.getMessage()); }
        });
        tabs.getTabs().add(new Tab("Entregadores", new VBox(6, lvEnt, eNome, eEmail, eVeic, bEnt)));

        d.getDialogPane().setContent(tabs);
        d.showAndWait();
    }

    @FXML private void handleVerHistorico() { EstiloUi.mostrarHistorico(tabelaPedidos.getSelectionModel().getSelectedItem()); }

    @FXML
    private void handleAbrirIndicadores() {
        try { TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaIndicadores.fxml"); }
        catch (IOException ignored) {}
    }

    @FXML
    private void handleSair() {
        sessao.encerrarSessao();
        try { TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaLoginCadastro.fxml"); }
        catch (IOException ignored) {}
    }
}
