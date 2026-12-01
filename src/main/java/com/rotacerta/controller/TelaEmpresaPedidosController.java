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

// Tela 03 (Empresa - Pedidos): Cadastro de pedidos, acompanhamento de status e acoes rapidas
public class TelaEmpresaPedidosController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private Label lblTituloTopo;
    @FXML private Label lblNomeEmpresa;
    @FXML private Button btnNavPedidos;
    @FXML private Button btnNavIndicadores;
    @FXML private Button btnGerenciarCadastros;
    @FXML private Button btnSair;

    @FXML private VBox cardCadastroPedido;
    @FXML private TextField txtDescricaoPedido;
    @FXML private ComboBox<Cliente> cbClientePedido;
    @FXML private ComboBox<Entregador> cbEntregadorPedido;
    @FXML private TextField txtEnderecoPedido;
    @FXML private DatePicker dpDataPrevista;
    @FXML private ComboBox<String> cbHorarioPrevisto;
    @FXML private Button btnCadastrarPedido;

    @FXML private VBox cardAcompanhamento;
    @FXML private ComboBox<String> cbFiltroStatus;
    @FXML private TextField txtBuscaPedido;
    @FXML private Label lblResumoContagem;
    @FXML private TableView<Pedido> tabelaPedidos;
    @FXML private TableColumn<Pedido, String> colPedCodigo;
    @FXML private TableColumn<Pedido, String> colPedDescricao;
    @FXML private TableColumn<Pedido, String> colPedCliente;
    @FXML private TableColumn<Pedido, String> colPedDataHora;
    @FXML private TableColumn<Pedido, String> colPedEntregador;
    @FXML private TableColumn<Pedido, String> colPedStatus;
    @FXML private TableColumn<Pedido, String> colPedReagendamento;

    @FXML private HBox barraAcoes;
    @FXML private Button btnAprovarReagendamento;
    @FXML private Button btnEnviarRota;
    @FXML private Button btnReatribuirEntregador;
    @FXML private Button btnVerHistorico;

    private SessaoSistema sessao;
    private Empresa empresaLogada;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Empresa) {
            empresaLogada = (Empresa) sessao.getUsuarioLogado();
        }
        aplicarVisual();
        configurarFormulario();
        configurarTabela();
        carregarCombosUsuarios();
        atualizarTabelaPedidos();
    }

    private void aplicarVisual() {
        EstiloUi.aplicarFundo(raizPane, EstiloUi.FUNDO_GERAL, 0);
        EstiloUi.aplicarFundo(barraTopo, EstiloUi.FUNDO_TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeEmpresa.setTextFill(Color.web("#CBD5E1"));

        EstiloUi.aplicarCartao(cardCadastroPedido);
        EstiloUi.aplicarCartao(cardAcompanhamento);

        EstiloUi.estilizarBotao(btnNavPedidos, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
        EstiloUi.estilizarBotao(btnNavIndicadores, EstiloUi.CINZA_BOTAO, Color.WHITE);
        EstiloUi.estilizarBotao(btnGerenciarCadastros, EstiloUi.CINZA_BOTAO, Color.WHITE);
        EstiloUi.estilizarBotao(btnSair, EstiloUi.VERMELHO_ERRO, Color.WHITE);

        EstiloUi.estilizarBotao(btnCadastrarPedido, EstiloUi.VERDE_SUCESSO, Color.WHITE);
        EstiloUi.estilizarBotao(btnAprovarReagendamento, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
        EstiloUi.estilizarBotao(btnEnviarRota, EstiloUi.VERDE_SUCESSO, Color.WHITE);
        EstiloUi.estilizarBotao(btnReatribuirEntregador, EstiloUi.LARANJA_ALERTA, Color.WHITE);
        EstiloUi.estilizarBotaoContorno(btnVerHistorico, EstiloUi.BORDA_SUAVE, EstiloUi.TEXTO_ESCURO);
    }

    private void configurarFormulario() {
        if (empresaLogada != null) {
            lblNomeEmpresa.setText(empresaLogada.getNome() + " • " + empresaLogada.getEndereco());
        }

        dpDataPrevista.setValue(LocalDate.now());
        cbHorarioPrevisto.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        cbHorarioPrevisto.getSelectionModel().select("14:00 - 18:00");

        cbClientePedido.setConverter(new StringConverter<Cliente>() {
            @Override
            public String toString(Cliente c) {
                return c == null ? "" : c.getNome() + " (" + c.getEmail() + ")";
            }

            @Override
            public Cliente fromString(String s) {
                return null;
            }
        });

        cbClientePedido.valueProperty().addListener((obs, antigo, novo) -> {
            if (novo != null) {
                txtEnderecoPedido.setText(novo.getEndereco());
            }
        });

        cbEntregadorPedido.setConverter(new StringConverter<Entregador>() {
            @Override
            public String toString(Entregador e) {
                if (e == null) return "";
                String status = e.isDisponivel() ? "Disponível" : "Indisponível";
                return e.getNome() + " • " + e.getVeiculo() + " (" + status + ")";
            }

            @Override
            public Entregador fromString(String s) {
                return null;
            }
        });

        cbFiltroStatus.getItems().add("Todos os status");
        for (StatusPedido st : StatusPedido.values()) {
            cbFiltroStatus.getItems().add(st.getDescricao());
        }
        cbFiltroStatus.getSelectionModel().selectFirst();
        cbFiltroStatus.valueProperty().addListener((obs, a, b) -> atualizarTabelaPedidos());
        txtBuscaPedido.textProperty().addListener((obs, a, b) -> atualizarTabelaPedidos());
    }

    private void configurarTabela() {
        colPedCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigoConfirmacao()));
        colPedDescricao.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescricao()));
        colPedCliente.setCellValueFactory(c -> new SimpleStringProperty(
                sessao.getControleUsuario().buscarNomePorId(c.getValue().getClienteId())));
        colPedDataHora.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDataHorarioResumo()));
        colPedEntregador.setCellValueFactory(c -> new SimpleStringProperty(
                sessao.getControleUsuario().buscarNomePorId(c.getValue().getEntregadorId())));

        colPedStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDescricao()));
        colPedStatus.setCellFactory(col -> new TableCell<Pedido, String>() {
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

        colPedReagendamento.setCellValueFactory(c -> {
            Pedido p = c.getValue();
            if (!p.getSugestaoReagendamentoResumo().isBlank()) {
                return new SimpleStringProperty("Sugerido: " + p.getSugestaoReagendamentoResumo());
            }
            if (!p.getMotivosInsucesso().isEmpty()) {
                return new SimpleStringProperty("Falha: " + p.getMotivosInsucesso().get(p.getMotivosInsucesso().size() - 1));
            }
            if (!p.getRecebidoPor().isBlank()) {
                return new SimpleStringProperty("Recebido: " + p.getRecebidoPor());
            }
            return new SimpleStringProperty("-");
        });
    }

    private void carregarCombosUsuarios() {
        ArrayList<Cliente> clientes = sessao.getControleUsuario().listarClientes();
        cbClientePedido.getItems().setAll(clientes);
        if (!clientes.isEmpty() && cbClientePedido.getValue() == null) {
            cbClientePedido.getSelectionModel().selectFirst();
        }

        ArrayList<Entregador> entregadores = sessao.getControleUsuario().listarEntregadores();
        cbEntregadorPedido.getItems().setAll(entregadores);
        if (!entregadores.isEmpty() && cbEntregadorPedido.getValue() == null) {
            cbEntregadorPedido.getSelectionModel().selectFirst();
        }
    }

    private void atualizarTabelaPedidos() {
        if (empresaLogada == null) return;
        ArrayList<Pedido> todos = sessao.getControlePedido().listarPorEmpresa(empresaLogada.getId());
        String filtroStatus = cbFiltroStatus.getValue();
        String busca = txtBuscaPedido.getText() == null ? "" : txtBuscaPedido.getText().trim().toLowerCase();

        ArrayList<Pedido> filtrados = new ArrayList<>();
        for (Pedido p : todos) {
            boolean bateStatus = (filtroStatus == null || filtroStatus.equals("Todos os status"))
                    || p.getStatus().getDescricao().equals(filtroStatus);
            if (!bateStatus) continue;

            if (!busca.isBlank()) {
                String nomeCliente = sessao.getControleUsuario().buscarNomePorId(p.getClienteId()).toLowerCase();
                boolean bateTexto = p.getCodigoConfirmacao().toLowerCase().contains(busca)
                        || p.getDescricao().toLowerCase().contains(busca)
                        || nomeCliente.contains(busca);
                if (!bateTexto) continue;
            }
            filtrados.add(p);
        }

        tabelaPedidos.getItems().setAll(filtrados);
        lblResumoContagem.setText(filtrados.size() + " de " + todos.size() + " pedido(s)");
    }

    @FXML
    private void handleCadastrarPedido() {
        if (empresaLogada == null) return;
        Cliente cli = cbClientePedido.getValue();
        Entregador ent = cbEntregadorPedido.getValue();

        try {
            Pedido criado = sessao.getControlePedido().cadastrarPedido(
                    txtDescricaoPedido.getText(),
                    empresaLogada.getId(),
                    cli == null ? null : cli.getId(),
                    ent == null ? null : ent.getId(),
                    txtEnderecoPedido.getText(),
                    dpDataPrevista.getValue(),
                    cbHorarioPrevisto.getValue(),
                    empresaLogada.getNome()
            );
            txtDescricaoPedido.clear();
            atualizarTabelaPedidos();
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Pedido Cadastrado",
                    "Pedido " + criado.getId() + " cadastrado!\nCódigo de confirmação gerado: "
                            + criado.getCodigoConfirmacao()
                            + "\nStatus inicial: " + criado.getStatus().getDescricao());
        } catch (PedidoInvalidoException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Cadastro de Pedido", e.getMessage());
        }
    }

    @FXML
    private void handleAprovarReagendamento() {
        Pedido selecionado = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Reagendamento", "Selecione um pedido na tabela.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Aprovar / Definir Reagendamento");
        String cabecalho = selecionado.getSugestaoReagendamentoResumo().isBlank()
                ? "Defina a nova data e horário para: " + selecionado.getDescricao()
                : "Cliente sugeriu: " + selecionado.getSugestaoReagendamentoResumo()
                  + (selecionado.getMotivoReagendamento().isBlank() ? "" : "\nMotivo: " + selecionado.getMotivoReagendamento());
        dialog.setHeaderText(cabecalho);

        ButtonType btnConfirmar = new ButtonType("Confirmar Reagendamento", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnConfirmar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(14));

        DatePicker dp = new DatePicker(selecionado.getDataSugerida() != null
                ? selecionado.getDataSugerida() : LocalDate.now().plusDays(1));
        ComboBox<String> cbHora = new ComboBox<>();
        cbHora.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        cbHora.setValue(selecionado.getHorarioSugerido().isBlank()
                ? selecionado.getHorarioPrevisto() : selecionado.getHorarioSugerido());

        grid.add(new Label("Nova data:"), 0, 0);
        grid.add(dp, 1, 0);
        grid.add(new Label("Novo horário:"), 0, 1);
        grid.add(cbHora, 1, 1);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> resp = dialog.showAndWait();
        if (resp.isPresent() && resp.get() == btnConfirmar) {
            try {
                sessao.getControlePedido().aprovarReagendamento(selecionado.getId(), dp.getValue(), cbHora.getValue());
                atualizarTabelaPedidos();
            } catch (PedidoInvalidoException e) {
                EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Reagendamento", e.getMessage());
            }
        }
    }

    @FXML
    private void handleEnviarRota() {
        Pedido selecionado = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Tentativa de Entrega", "Selecione um pedido na tabela.");
            return;
        }
        try {
            sessao.getControlePedido().enviarParaTentativa(selecionado.getId());
            atualizarTabelaPedidos();
        } catch (PedidoInvalidoException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Tentativa de Entrega", e.getMessage());
        }
    }

    @FXML
    private void handleReatribuirEntregador() {
        Pedido selecionado = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Reatribuir Entregador", "Selecione um pedido na tabela.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reatribuir Entregador");
        dialog.setHeaderText("Escolha o entregador responsável por " + selecionado.getDescricao());

        ButtonType btnSalvar = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvar, ButtonType.CANCEL);

        ComboBox<Entregador> cb = new ComboBox<>();
        cb.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        cb.setConverter(cbEntregadorPedido.getConverter());
        cb.setPrefWidth(320);
        for (Entregador ent : cb.getItems()) {
            if (ent.getId().equals(selecionado.getEntregadorId())) {
                cb.setValue(ent);
                break;
            }
        }

        VBox box = new VBox(8, new Label("Entregador:"), cb);
        box.setPadding(new Insets(14));
        dialog.getDialogPane().setContent(box);

        Optional<ButtonType> resp = dialog.showAndWait();
        if (resp.isPresent() && resp.get() == btnSalvar && cb.getValue() != null) {
            try {
                sessao.getControlePedido().reatribuirEntregador(
                        selecionado.getId(), cb.getValue().getId(), cb.getValue().getNome());
                atualizarTabelaPedidos();
            } catch (PedidoInvalidoException e) {
                EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Reatribuir Entregador", e.getMessage());
            }
        }
    }

    @FXML
    private void handleVerHistorico() {
        Pedido selecionado = tabelaPedidos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Histórico", "Selecione um pedido na tabela.");
            return;
        }
        EstiloUi.mostrarHistoricoPedido(selecionado);
    }

    // Modal simples para a empresa gerenciar clientes e entregadores sem criar uma 6a tela
    @FXML
    private void handleGerenciarCadastros() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Gerenciar Clientes e Entregadores");
        dialog.setHeaderText("Cadastre novos clientes ou entregadores vinculados ao sistema");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TabPane abas = new TabPane();
        abas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        abas.setPrefWidth(620);
        abas.setPrefHeight(390);

        // Aba Clientes
        ListView<Cliente> listaCli = new ListView<>();
        listaCli.getItems().setAll(sessao.getControleUsuario().listarClientes());
        TextField cliNome = new TextField();
        cliNome.setPromptText("Nome completo");
        TextField cliDoc = new TextField();
        cliDoc.setPromptText("CPF");
        TextField cliTel = new TextField();
        cliTel.setPromptText("Telefone");
        TextField cliEmail = new TextField();
        cliEmail.setPromptText("E-mail (senha inicial: 123)");
        TextField cliEnd = new TextField();
        cliEnd.setPromptText("Endereço em Vitória da Conquista");
        Button btnAddCli = new Button("Adicionar Cliente");
        EstiloUi.estilizarBotao(btnAddCli, EstiloUi.VERDE_SUCESSO, Color.WHITE);
        btnAddCli.setOnAction(ev -> {
            try {
                sessao.getControleUsuario().cadastrarUsuario(
                        PerfilUsuario.USUARIO, cliNome.getText(), cliDoc.getText(),
                        cliTel.getText(), cliEmail.getText(), "123", cliEnd.getText());
                cliNome.clear();
                cliDoc.clear();
                cliTel.clear();
                cliEmail.clear();
                cliEnd.clear();
                listaCli.getItems().setAll(sessao.getControleUsuario().listarClientes());
                carregarCombosUsuarios();
            } catch (Exception ex) {
                EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Novo Cliente", ex.getMessage());
            }
        });
        VBox boxCli = new VBox(8, listaCli, new HBox(8, cliNome, cliDoc), new HBox(8, cliTel, cliEmail),
                cliEnd, btnAddCli);
        boxCli.setPadding(new Insets(10));
        Tab tabCli = new Tab("Clientes", boxCli);

        // Aba Entregadores
        ListView<Entregador> listaEnt = new ListView<>();
        listaEnt.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        TextField entNome = new TextField();
        entNome.setPromptText("Nome do entregador");
        TextField entDoc = new TextField();
        entDoc.setPromptText("CPF");
        TextField entTel = new TextField();
        entTel.setPromptText("Telefone");
        TextField entEmail = new TextField();
        entEmail.setPromptText("E-mail (senha inicial: 123)");
        TextField entVeic = new TextField();
        entVeic.setPromptText("Veículo (ex: Moto CG 160)");
        Button btnAddEnt = new Button("Adicionar Entregador");
        EstiloUi.estilizarBotao(btnAddEnt, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
        Button btnToggleEnt = new Button("Alternar Disponível/Indisponível");
        EstiloUi.estilizarBotaoContorno(btnToggleEnt, EstiloUi.BORDA_SUAVE, EstiloUi.TEXTO_ESCURO);
        btnAddEnt.setOnAction(ev -> {
            try {
                sessao.getControleUsuario().cadastrarUsuario(
                        PerfilUsuario.ENTREGADOR, entNome.getText(), entDoc.getText(),
                        entTel.getText(), entEmail.getText(), "123", entVeic.getText());
                entNome.clear();
                entDoc.clear();
                entTel.clear();
                entEmail.clear();
                entVeic.clear();
                listaEnt.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
                carregarCombosUsuarios();
            } catch (Exception ex) {
                EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Novo Entregador", ex.getMessage());
            }
        });
        btnToggleEnt.setOnAction(ev -> {
            Entregador sel = listaEnt.getSelectionModel().getSelectedItem();
            if (sel != null) {
                sessao.getControleUsuario().alternarDisponibilidadeEntregador(sel.getId(), !sel.isDisponivel());
                listaEnt.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
                carregarCombosUsuarios();
            }
        });
        VBox boxEnt = new VBox(8, listaEnt, new HBox(8, entNome, entDoc), new HBox(8, entTel, entEmail),
                entVeic, new HBox(8, btnAddEnt, btnToggleEnt));
        boxEnt.setPadding(new Insets(10));
        Tab tabEnt = new Tab("Entregadores", boxEnt);

        abas.getTabs().addAll(tabCli, tabEnt);
        dialog.getDialogPane().setContent(abas);
        dialog.showAndWait();
    }

    @FXML
    private void handleAbrirIndicadores() {
        try {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaIndicadores.fxml");
        } catch (IOException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.ERROR, "Erro", "Não foi possível abrir o painel de indicadores.");
        }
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
