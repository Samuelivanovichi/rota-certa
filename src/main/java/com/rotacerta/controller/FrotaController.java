package com.rotacerta.controller;

import com.rotacerta.algorithm.RoteirizadorMultiEntregador.ResultadoRoteirizacao;
import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import com.rotacerta.view.PaletaCoresRota;
import com.rotacerta.view.PaletaCoresRota.OpcaoCor;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;

// Tela de gerenciamento da frota de entregadores da loja
public class FrotaController {

    @FXML private VBox cardVincularEntregador;
    @FXML private Button btnNovoEntregadorLoja;
    @FXML private TextField txtCodigoEntregadorVincular;
    @FXML private Button btnVincularEntregador;

    @FXML private VBox cardMetricTotal;
    @FXML private VBox cardMetricDisponiveis;
    @FXML private VBox cardMetricCapacidade;
    @FXML private Label lblTotalEntregadores;
    @FXML private Label lblTotalDisponiveis;
    @FXML private Label lblCapacidadeTotal;
    @FXML private FlowPane flowFrotaCards;

    private SessaoService sessaoService = SessaoService.getInstance();
    private Empresa empresaLogada;

    @FXML
    public void initialize() {
        empresaLogada = sessaoService.getEmpresaLogada();
        if (empresaLogada == null) {
            throw new IllegalStateException("Tela de frota exige perfil EMPRESA.");
        }

        EstiloUi.aplicarPainelBranco(cardVincularEntregador);
        EstiloUi.aplicarPainelBranco(cardMetricTotal);
        EstiloUi.aplicarPainelBranco(cardMetricDisponiveis);
        EstiloUi.aplicarPainelBranco(cardMetricCapacidade);
        EstiloUi.aplicarBotaoSecundario(btnNovoEntregadorLoja);
        EstiloUi.aplicarBotaoPrimario(btnVincularEntregador);

        renderizarFrota();
    }

    private void renderizarFrota() {
        ArrayList<Entregador> entregadores = sessaoService.getUsuarioService()
                .listarEntregadoresDaEmpresa(empresaLogada.getId());

        int disponiveis = 0;
        int capacidadeAtiva = 0;
        for (Entregador ent : entregadores) {
            if (ent.isDisponivel()) {
                disponiveis++;
                capacidadeAtiva += ent.getCapacidadeMaxima();
            }
        }

        lblTotalEntregadores.setText(String.valueOf(entregadores.size()));
        lblTotalDisponiveis.setText(disponiveis + " / " + entregadores.size());
        lblCapacidadeTotal.setText(capacidadeAtiva + " entregas");

        flowFrotaCards.getChildren().clear();
        if (entregadores.isEmpty()) {
            Label vazio = new Label(
                    "Nenhum entregador vinculado a esta loja. Adicione pelo código ENT-XXXX acima ou cadastre um novo entregador.");
            vazio.setTextFill(Color.web("#4B5563"));
            vazio.setFont(Font.font("System", 12.5));
            vazio.setWrapText(true);
            flowFrotaCards.getChildren().add(vazio);
            return;
        }

        for (Entregador ent : entregadores) {
            flowFrotaCards.getChildren().add(criarCardEntregador(ent));
        }
    }

    private VBox criarCardEntregador(Entregador ent) {
        VBox card = new VBox(9);
        card.setPrefWidth(320);
        card.setPadding(new Insets(12));
        EstiloUi.aplicarPainelBranco(card);

        Circle corDot = new Circle(8, Color.web(ent.getCorRotaHex()));
        corDot.setStroke(Color.web("#CBD5E1"));
        corDot.setStrokeWidth(1.2);

        Label lblNome = new Label(ent.getNome());
        lblNome.setFont(Font.font("System", FontWeight.BOLD, 14));
        lblNome.setTextFill(Color.web("#111827"));
        lblNome.setWrapText(true);

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        Label badgeDisp = ent.isDisponivel()
                ? EstiloUi.criarBadge("Disponível", "#DCFCE7", "#166534")
                : EstiloUi.criarBadge("Indisponível", "#F3F4F6", "#4B5563");

        HBox topo = new HBox(8, corDot, lblNome, espaco, badgeDisp);
        topo.setAlignment(Pos.CENTER_LEFT);

        int qtdLojas = ent.getEmpresasVinculadasIds().size();
        Label lblCodigo = new Label("Código: " + ent.getCodigoVinculo()
                + " • Atua em " + qtdLojas + (qtdLojas == 1 ? " loja" : " lojas"));
        EstiloUi.estilizarPillCodigo(lblCodigo);

        Label lblVeiculo = new Label("Veículo: " + ent.getVeiculo().getDescricao()
                + String.format(" • Vel. fixa: %.0f km/h", ent.getVeiculo().getVelocidadeMediaKmH()));
        lblVeiculo.setFont(Font.font("System", FontWeight.BOLD, 12));
        lblVeiculo.setTextFill(Color.web("#1F2937"));

        String rendimentoTxt = ent.getVeiculo() == TipoVeiculo.BICICLETA
                ? "0 km/L (sem combustível)"
                : String.format(Locale.ROOT, "%.1f km/L (média do veículo)", ent.getConsumoKmPorLitro());
        Label lblConsumo = new Label("Consumo: " + rendimentoTxt);
        lblConsumo.setTextFill(Color.web("#4B5563"));
        lblConsumo.setFont(Font.font("System", 12));

        Label lblCapacidade = new Label("Capacidade por viagem: " + ent.getCapacidadeMaxima() + " entregas");
        lblCapacidade.setTextFill(Color.web("#4B5563"));
        lblCapacidade.setFont(Font.font("System", 12));

        Button btnAlternar = new Button(
                ent.isDisponivel() ? "Marcar Indisponível" : "Marcar Disponível");
        EstiloUi.aplicarBotaoSecundario(btnAlternar);
        HBox.setHgrow(btnAlternar, Priority.ALWAYS);
        btnAlternar.setMaxWidth(Double.MAX_VALUE);
        btnAlternar.setOnAction(e -> {
            boolean novoEstado = !ent.isDisponivel();
            try {
                sessaoService.getUsuarioService().atualizarDisponibilidadeEntregador(ent.getId(), novoEstado);
                String extraRecalc = "";
                if (!novoEstado) {
                    extraRecalc = recalcularRotasEmAndamentoSemEntregador();
                }
                renderizarFrota();
                MainController.notificar(
                        ent.getNome() + " agora está " + (novoEstado ? "Disponível" : "Indisponível") + "." + extraRecalc,
                        MainController.TipoToast.INFO);
            } catch (UsuarioNaoEncontradoException ex) {
                EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Erro", ex.getMessage());
            }
        });

        Button btnDesvincular = new Button("Desvincular");
        EstiloUi.aplicarBotaoPerigo(btnDesvincular);
        btnDesvincular.setOnAction(e -> {
            sessaoService.getUsuarioService().desvincularEntregadorDaEmpresa(empresaLogada.getId(), ent.getId());
            String extraRecalc = recalcularRotasEmAndamentoSemEntregador();
            renderizarFrota();
            MainController.notificar(
                    ent.getNome() + " desvinculado de " + empresaLogada.getNome() + "." + extraRecalc,
                    MainController.TipoToast.INFO);
        });

        HBox acoes = new HBox(8, btnAlternar, btnDesvincular);

        card.getChildren().addAll(
                topo, lblCodigo, new Separator(), lblVeiculo, lblConsumo, lblCapacidade, acoes);
        return card;
    }

    private String recalcularRotasEmAndamentoSemEntregador() {
        ArrayList<Encomenda> emRotaLoja = new ArrayList<>();
        for (Encomenda enc : sessaoService.getEncomendaService().listarPorEmpresa(empresaLogada.getId())) {
            if (enc.getStatus() == StatusEntrega.EM_ROTA) {
                emRotaLoja.add(enc);
            }
        }
        if (emRotaLoja.isEmpty()) {
            return "";
        }

        ArrayList<Entregador> restantesDisponiveis = new ArrayList<>();
        for (Entregador ent : sessaoService.getUsuarioService().listarEntregadoresDaEmpresa(empresaLogada.getId())) {
            if (ent.isDisponivel() && ent.getCapacidadeMaxima() > 0) {
                restantesDisponiveis.add(ent);
            }
        }

        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();
        boolean cobrirTodas = !restantesDisponiveis.isEmpty();
        ResultadoRoteirizacao recalculo = sessaoService.getRoteirizadorMultiEntregador().calcularRotasParaLista(
                empresaLogada, emRotaLoja, restantesDisponiveis, clientes, 5.89, cobrirTodas);

        sessaoService.getEncomendaService().reatribuirRotasEmAndamento(
                recalculo.getRotas(), recalculo.getEncomendasExcedentes());

        int excedentes = recalculo.getEncomendasExcedentes().size();
        int redistribuidas = emRotaLoja.size() - excedentes;
        return " Entregas em rota recalculadas (" + redistribuidas + " alocada(s), "
                + excedentes + " retornada(s) como confirmadas).";
    }

    @FXML
    private void onVincularEntregador() {
        String codigo = txtCodigoEntregadorVincular.getText();
        try {
            Entregador vinculado = sessaoService.getUsuarioService()
                    .vincularEntregadorPorCodigo(empresaLogada.getId(), codigo);
            txtCodigoEntregadorVincular.clear();
            renderizarFrota();
            MainController.notificar(
                    "Entregador " + vinculado.getNome() + " (" + vinculado.getCodigoVinculo()
                            + ") vinculado a " + empresaLogada.getNome() + ".",
                    MainController.TipoToast.SUCESSO);
        } catch (UsuarioNaoEncontradoException | CadastroDuplicadoException | IllegalArgumentException ex) {
            MainController.notificar(ex.getMessage(), MainController.TipoToast.ERRO);
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Vínculo de Entregador", ex.getMessage());
        }
    }

    @FXML
    private void onCadastrarEntregadorLoja() {
        Dialog<Entregador> dialog = new Dialog<>();
        dialog.setTitle("Cadastrar Novo Entregador");
        dialog.setHeaderText("Cadastre um entregador para " + empresaLogada.getNome()
                + " (ele receberá um código ENT-XXXX e também poderá atuar em outras lojas)");

        ButtonType btnSalvarType = new ButtonType("Cadastrar na Loja", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancelarType = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvarType, btnCancelarType);

        TextField txtNome = new TextField();
        txtNome.setPromptText("Nome completo");
        TextField txtLogin = new TextField();
        txtLogin.setPromptText("Login");
        PasswordField txtSenha = new PasswordField();
        txtSenha.setPromptText("Senha");

        ComboBox<TipoVeiculo> cmbVeiculo = new ComboBox<>();
        cmbVeiculo.getItems().setAll(TipoVeiculo.values());
        cmbVeiculo.setValue(TipoVeiculo.MOTO);

        TextField txtConsumo = new TextField("35.0");
        txtConsumo.setPromptText("Ex: 38.5");

        cmbVeiculo.valueProperty().addListener((obs, o, novo) -> {
            if (novo == TipoVeiculo.BICICLETA) {
                txtConsumo.setText("0.0");
                txtConsumo.setDisable(true);
            } else if (novo != null) {
                txtConsumo.setDisable(false);
                txtConsumo.setText(String.format(Locale.ROOT, "%.1f", novo.getRendimentoKmPorLitro()));
            }
        });

        Spinner<Integer> spnCap = new Spinner<>(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 4));

        ComboBox<OpcaoCor> cmbCor = new ComboBox<>();
        PaletaCoresRota.configurarCombo(cmbCor);
        HBox previaCor = PaletaCoresRota.criarPreviaRota(cmbCor.getValue());
        cmbCor.valueProperty().addListener((obs, o, novaCor) ->
                PaletaCoresRota.atualizarPreviaRota(previaCor, novaCor));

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
        grid.addRow(3, new Label("Tipo de Veículo:"), cmbVeiculo);
        grid.addRow(4, new Label("Consumo (km/L):"), txtConsumo);
        grid.addRow(5, new Label("Capacidade Máx.:"), spnCap);
        grid.addRow(6, new Label("Cor da Rota:"), cmbCor);
        grid.add(previaCor, 1, 7);
        grid.add(lblErro, 0, 8, 2, 1);

        dialog.getDialogPane().setContent(grid);

        Button btnOk = (Button) dialog.getDialogPane().lookupButton(btnSalvarType);
        EstiloUi.aplicarBotaoPrimario(btnOk);
        Button btnCancel = (Button) dialog.getDialogPane().lookupButton(btnCancelarType);
        EstiloUi.aplicarBotaoSecundario(btnCancel);

        btnOk.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (txtNome.getText().isBlank() || txtLogin.getText().isBlank() || txtSenha.getText().isBlank()) {
                    lblErro.setText("Preencha nome, login e senha.");
                    event.consume();
                    return;
                }
                TipoVeiculo tipo = cmbVeiculo.getValue();
                double consumo = 0.0;
                if (tipo != TipoVeiculo.BICICLETA) {
                    try {
                        consumo = Double.parseDouble(txtConsumo.getText().trim().replace(",", "."));
                        if (consumo <= 0) {
                            throw new NumberFormatException();
                        }
                    } catch (NumberFormatException ex) {
                        lblErro.setText("Informe um consumo (km/L) válido maior que zero.");
                        event.consume();
                        return;
                    }
                }
                Entregador criado = sessaoService.getUsuarioService().cadastrarEntregador(
                        txtNome.getText(),
                        txtLogin.getText(),
                        txtSenha.getText(),
                        tipo,
                        consumo,
                        spnCap.getValue(),
                        cmbCor.getValue().getHex(),
                        empresaLogada.getId());
                dialog.setResult(criado);
            } catch (CadastroDuplicadoException | IllegalArgumentException ex) {
                lblErro.setText(ex.getMessage());
                event.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == btnSalvarType ? dialog.getResult() : null);

        Optional<Entregador> res = dialog.showAndWait();
        if (res.isPresent()) {
            Entregador ent = res.get();
            renderizarFrota();
            MainController.notificar(
                    "Entregador " + ent.getNome() + " cadastrado (código " + ent.getCodigoVinculo()
                            + ") na frota desta loja.",
                    MainController.TipoToast.SUCESSO);
        }
    }
}
