package com.rotacerta.controller;

import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.BairroConquista;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TurnoEntrega;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

// Tela de pedidos, agendamento de turno e clientes vinculados da empresa
public class PedidosController {

    private static final String FILTRO_TODOS_STATUS = "Todos os Status";
    private static final String FILTRO_TODOS_TURNOS = "Todos os Turnos";

    @FXML private Label lblResumoBase;
    @FXML private VBox cardClientesLoja;
    @FXML private Label lblQtdClientesEmpresa;
    @FXML private Button btnNovoClienteLoja;
    @FXML private TextField txtCodigoClienteVincular;
    @FXML private Button btnVincularCliente;

    @FXML private VBox cardNovaEncomenda;
    @FXML private TextField txtNomeEncomenda;
    @FXML private TextField txtCodigoEntrega;
    @FXML private Button btnGerarCodigo;
    @FXML private ComboBox<Cliente> cmbClienteDestino;
    @FXML private DatePicker dpDataPrevista;
    @FXML private ComboBox<TurnoEntrega> cmbTurnoEntrega;
    @FXML private Button btnCadastrarEncomenda;
    @FXML private Label lblFeedbackCliente;

    @FXML private VBox cardTabelaPedidos;
    @FXML private Label lblContadores;
    @FXML private ComboBox<String> cmbFiltroTurno;
    @FXML private ComboBox<String> cmbFiltroStatus;

    @FXML private TableView<Encomenda> tabelaEncomendas;
    @FXML private TableColumn<Encomenda, String> colCodigo;
    @FXML private TableColumn<Encomenda, String> colNome;
    @FXML private TableColumn<Encomenda, String> colCliente;
    @FXML private TableColumn<Encomenda, String> colBairro;
    @FXML private TableColumn<Encomenda, String> colAgendamento;
    @FXML private TableColumn<Encomenda, StatusEntrega> colStatus;
    @FXML private TableColumn<Encomenda, Void> colAcoes;

    private SessaoService sessaoService = SessaoService.getInstance();
    private Empresa empresaLogada;

    @FXML
    public void initialize() {
        empresaLogada = sessaoService.getEmpresaLogada();
        if (empresaLogada == null) {
            throw new IllegalStateException("Tela de pedidos exige perfil EMPRESA.");
        }

        aplicarEstilos();

        lblResumoBase.setText("Loja: " + empresaLogada.getEnderecoCompleto());
        txtCodigoEntrega.setText(Encomenda.gerarCodigoPadrao());
        dpDataPrevista.setValue(LocalDate.now());
        cmbTurnoEntrega.getItems().setAll(TurnoEntrega.values());
        cmbTurnoEntrega.setValue(TurnoEntrega.MANHA);

        configurarComboClientes();
        recarregarClientesDaEmpresa(null);
        configurarFiltros();
        configurarTabela();
        atualizarTabela();
    }

    private void aplicarEstilos() {
        EstiloUi.aplicarPainelBranco(cardClientesLoja);
        EstiloUi.aplicarPainelBranco(cardNovaEncomenda);
        EstiloUi.aplicarPainelBranco(cardTabelaPedidos);

        EstiloUi.estilizarBadge(lblResumoBase, "#DBEAFE", "#1E40AF");
        EstiloUi.estilizarBadge(lblQtdClientesEmpresa, "#DCFCE7", "#166534");

        EstiloUi.aplicarBotaoSecundario(btnNovoClienteLoja);
        EstiloUi.aplicarBotaoPrimario(btnVincularCliente);
        EstiloUi.aplicarBotaoSecundario(btnGerarCodigo);
        EstiloUi.aplicarBotaoPrimario(btnCadastrarEncomenda);
    }

    private void configurarComboClientes() {
        cmbClienteDestino.setCellFactory(lv -> criarCelulaCliente());
        cmbClienteDestino.setButtonCell(criarCelulaCliente());

        cmbClienteDestino.valueProperty().addListener((obs, antigo, cli) -> {
            if (cli == null) {
                lblFeedbackCliente.setText("Nenhum cliente selecionado. Vincule pelo código CL-XXXX ou cadastre um cliente.");
            } else {
                lblFeedbackCliente.setText("Endereço: " + cli.getEnderecoCompleto()
                        + " • Tel: " + cli.getTelefone() + " • Cód: " + cli.getCodigoVinculo());
            }
        });
    }

    private void recarregarClientesDaEmpresa(Cliente selecionar) {
        ArrayList<Cliente> clientesDaEmpresa = sessaoService.getUsuarioService()
                .listarClientesDaEmpresa(empresaLogada.getId());

        lblQtdClientesEmpresa.setText(clientesDaEmpresa.size()
                + (clientesDaEmpresa.size() == 1 ? " cliente" : " clientes"));

        cmbClienteDestino.getItems().setAll(clientesDaEmpresa);
        if (selecionar != null && clientesDaEmpresa.contains(selecionar)) {
            cmbClienteDestino.setValue(selecionar);
        } else if (!clientesDaEmpresa.isEmpty()) {
            cmbClienteDestino.setValue(clientesDaEmpresa.get(0));
        } else {
            cmbClienteDestino.setValue(null);
        }
    }

    private ListCell<Cliente> criarCelulaCliente() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Cliente cli, boolean empty) {
                super.updateItem(cli, empty);
                if (empty || cli == null) {
                    setText(null);
                } else {
                    setText(cli.getNome() + " [" + cli.getCodigoVinculo() + "] — " + cli.getBairro().getNome());
                }
            }
        };
    }

    private void configurarFiltros() {
        cmbFiltroTurno.getItems().add(FILTRO_TODOS_TURNOS);
        for (TurnoEntrega t : TurnoEntrega.values()) {
            cmbFiltroTurno.getItems().add(t.getDescricao());
        }
        cmbFiltroTurno.setValue(FILTRO_TODOS_TURNOS);
        cmbFiltroTurno.valueProperty().addListener((obs, o, n) -> atualizarTabela());

        cmbFiltroStatus.getItems().add(FILTRO_TODOS_STATUS);
        for (StatusEntrega st : StatusEntrega.values()) {
            cmbFiltroStatus.getItems().add(st.getDescricao());
        }
        cmbFiltroStatus.setValue(FILTRO_TODOS_STATUS);
        cmbFiltroStatus.valueProperty().addListener((obs, o, n) -> atualizarTabela());
    }

    private void configurarTabela() {
        colCodigo.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCodigoEntrega()));
        colNome.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getNome()));

        colCliente.setCellValueFactory(data -> {
            Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(data.getValue().getClienteId());
            return new SimpleStringProperty(cli != null ? cli.getNome() : "Cliente removido");
        });

        colBairro.setCellValueFactory(data -> {
            Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(data.getValue().getClienteId());
            return new SimpleStringProperty(cli != null ? cli.getBairro().getNome() : "—");
        });

        colAgendamento.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getAgendamentoResumo()));

        colStatus.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getStatus()));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(StatusEntrega status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setGraphic(EstiloUi.criarBadgeStatus(status));
                    setText(null);
                }
            }
        });

        colAcoes.setCellFactory(col -> new TableCell<>() {
            private Button btnAprovar = new Button("Aprovar");
            private Button btnHist = new Button("Hist.");
            private Button btnExcluir = new Button("X");
            private HBox box = new HBox(5);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                EstiloUi.aplicarBotaoVerde(btnAprovar);
                btnAprovar.setPadding(new Insets(3, 7, 3, 7));

                EstiloUi.aplicarBotaoSecundario(btnHist);
                btnHist.setPadding(new Insets(3, 7, 3, 7));

                EstiloUi.aplicarBotaoPerigo(btnExcluir);
                btnExcluir.setPadding(new Insets(3, 7, 3, 7));

                btnAprovar.setOnAction(e -> {
                    Encomenda item = getTableView().getItems().get(getIndex());
                    sessaoService.getEncomendaService().aprovarReagendamento(item.getId());
                    atualizarTabela();
                    MainController.notificar(
                            "Reagendamento de " + item.getCodigoEntrega() + " aceito! Encomenda liberada para expedição.",
                            MainController.TipoToast.SUCESSO);
                });

                btnHist.setOnAction(e -> {
                    Encomenda item = getTableView().getItems().get(getIndex());
                    EstiloUi.mostrarHistorico(item);
                });

                btnExcluir.setOnAction(e -> {
                    Encomenda item = getTableView().getItems().get(getIndex());
                    try {
                        sessaoService.getEncomendaService().removerEncomendaSePendente(item.getId());
                        atualizarTabela();
                        MainController.notificar("Encomenda " + item.getCodigoEntrega() + " removida.",
                                MainController.TipoToast.INFO);
                    } catch (IllegalStateException ex) {
                        EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Ação não permitida", ex.getMessage());
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Encomenda enc = getTableView().getItems().get(getIndex());
                    box.getChildren().clear();
                    if (enc.getStatus() == StatusEntrega.REAGENDADA) {
                        box.getChildren().add(btnAprovar);
                    }
                    box.getChildren().add(btnHist);
                    boolean podeExcluir = enc.getStatus() != StatusEntrega.EM_ROTA
                            && enc.getStatus() != StatusEntrega.ENTREGUE;
                    btnExcluir.setDisable(!podeExcluir);
                    box.getChildren().add(btnExcluir);
                    setGraphic(box);
                }
            }
        });
    }

    private void atualizarTabela() {
        ArrayList<Encomenda> todas = sessaoService.getEncomendaService().listarPorEmpresa(empresaLogada.getId());
        String filtroStatus = cmbFiltroStatus.getValue();
        String filtroTurno = cmbFiltroTurno.getValue();

        ArrayList<Encomenda> filtradas = new ArrayList<>();
        int confirmadas = 0, aguardando = 0, reagendadas = 0, emRota = 0, entregues = 0;

        for (Encomenda e : todas) {
            if (e.getStatus() == StatusEntrega.CONFIRMADA) confirmadas++;
            else if (e.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO) aguardando++;
            else if (e.getStatus() == StatusEntrega.REAGENDADA) reagendadas++;
            else if (e.getStatus() == StatusEntrega.EM_ROTA) emRota++;
            else if (e.getStatus() == StatusEntrega.ENTREGUE) entregues++;

            boolean okStatus = filtroStatus == null || FILTRO_TODOS_STATUS.equals(filtroStatus)
                    || e.getStatus().getDescricao().equals(filtroStatus);
            boolean okTurno = filtroTurno == null || FILTRO_TODOS_TURNOS.equals(filtroTurno)
                    || e.getTurno().getDescricao().equals(filtroTurno);
            if (okStatus && okTurno) {
                filtradas.add(e);
            }
        }

        tabelaEncomendas.getItems().setAll(filtradas);
        lblContadores.setText(String.format(
                "%d total • %d confirmadas • %d aguardando • %d reagendadas • %d em rota • %d entregues",
                todas.size(), confirmadas, aguardando, reagendadas, emRota, entregues));
    }

    @FXML
    private void onVincularCliente() {
        String codigo = txtCodigoClienteVincular.getText();
        try {
            Cliente vinculado = sessaoService.getUsuarioService()
                    .vincularClientePorCodigo(empresaLogada.getId(), codigo);
            txtCodigoClienteVincular.clear();
            recarregarClientesDaEmpresa(vinculado);
            atualizarTabela();
            MainController.notificar(
                    "Cliente " + vinculado.getNome() + " (" + vinculado.getCodigoVinculo()
                            + ") vinculado a " + empresaLogada.getNome() + ".",
                    MainController.TipoToast.SUCESSO);
        } catch (UsuarioNaoEncontradoException | CadastroDuplicadoException | IllegalArgumentException ex) {
            MainController.notificar(ex.getMessage(), MainController.TipoToast.ERRO);
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Vínculo de Cliente", ex.getMessage());
        }
    }

    @FXML
    private void onAbrirCadastroClienteLoja() {
        Dialog<Cliente> dialog = new Dialog<>();
        dialog.setTitle("Cadastrar Novo Cliente");
        dialog.setHeaderText("Cadastre um cliente para " + empresaLogada.getNome());

        ButtonType btnSalvarType = new ButtonType("Cadastrar e Vincular", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancelarType = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvarType, btnCancelarType);

        TextField txtNome = new TextField();
        txtNome.setPromptText("Nome completo");
        TextField txtLogin = new TextField();
        txtLogin.setPromptText("Login");
        PasswordField txtSenha = new PasswordField();
        txtSenha.setPromptText("Senha");
        TextField txtTel = new TextField();
        txtTel.setPromptText("(77) 99999-0000");
        TextField txtEnd = new TextField();
        txtEnd.setPromptText("Rua, número e complemento");

        ComboBox<BairroConquista> cmbBairro = new ComboBox<>();
        cmbBairro.getItems().setAll(BairroConquista.values());
        cmbBairro.setValue(BairroConquista.CENTRO);

        Label lblErro = new Label();
        lblErro.setTextFill(Color.web("#B91C1C"));
        lblErro.setFont(Font.font("System", FontWeight.BOLD, 12));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, new Label("Nome:"), txtNome);
        grid.addRow(1, new Label("Login:"), txtLogin);
        grid.addRow(2, new Label("Senha:"), txtSenha);
        grid.addRow(3, new Label("Telefone:"), txtTel);
        grid.addRow(4, new Label("Endereço:"), txtEnd);
        grid.addRow(5, new Label("Bairro:"), cmbBairro);
        grid.add(lblErro, 0, 6, 2, 1);

        dialog.getDialogPane().setContent(grid);

        Button btnOk = (Button) dialog.getDialogPane().lookupButton(btnSalvarType);
        EstiloUi.aplicarBotaoPrimario(btnOk);
        Button btnCancel = (Button) dialog.getDialogPane().lookupButton(btnCancelarType);
        EstiloUi.aplicarBotaoSecundario(btnCancel);

        btnOk.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (txtNome.getText().isBlank() || txtLogin.getText().isBlank()
                        || txtSenha.getText().isBlank() || txtTel.getText().isBlank()
                        || txtEnd.getText().isBlank() || cmbBairro.getValue() == null) {
                    lblErro.setText("Preencha todos os campos do cliente.");
                    event.consume();
                    return;
                }
                Cliente criado = sessaoService.getUsuarioService().cadastrarCliente(
                        txtNome.getText(), txtLogin.getText(), txtSenha.getText(),
                        txtTel.getText(), txtEnd.getText(), cmbBairro.getValue(), empresaLogada.getId());
                dialog.setResult(criado);
            } catch (CadastroDuplicadoException | IllegalArgumentException ex) {
                lblErro.setText(ex.getMessage());
                event.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == btnSalvarType ? dialog.getResult() : null);

        Optional<Cliente> resultado = dialog.showAndWait();
        if (resultado.isPresent()) {
            Cliente cli = resultado.get();
            recarregarClientesDaEmpresa(cli);
            atualizarTabela();
            MainController.notificar(
                    "Cliente " + cli.getNome() + " cadastrado (código " + cli.getCodigoVinculo() + ").",
                    MainController.TipoToast.SUCESSO);
        }
    }

    @FXML
    private void onGerarCodigo() {
        txtCodigoEntrega.setText(Encomenda.gerarCodigoPadrao());
    }

    @FXML
    private void onCadastrarEncomenda() {
        String nome = txtNomeEncomenda.getText();
        String codigo = txtCodigoEntrega.getText();
        Cliente cliente = cmbClienteDestino.getValue();
        LocalDate dataPrev = dpDataPrevista.getValue();
        TurnoEntrega turno = cmbTurnoEntrega.getValue();

        if (nome == null || nome.isBlank()) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Campo obrigatório", "Informe a descrição da encomenda.");
            return;
        }
        if (cliente == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Cliente obrigatório",
                    "Vincule ou selecione um cliente desta loja primeiro.");
            return;
        }
        if (dataPrev == null || turno == null) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Agendamento", "Selecione a data e o turno previstos.");
            return;
        }

        Encomenda criada = sessaoService.getEncomendaService().cadastrarEncomenda(
                nome, codigo, empresaLogada.getId(), cliente.getId(), dataPrev, turno);

        txtNomeEncomenda.clear();
        txtCodigoEntrega.setText(Encomenda.gerarCodigoPadrao());
        atualizarTabela();
        MainController.notificar(
                "Pedido " + criada.getCodigoEntrega() + " agendado para " + criada.getAgendamentoResumo()
                        + " (aguardando confirmação de " + cliente.getNome() + ").",
                MainController.TipoToast.SUCESSO);
    }
}
