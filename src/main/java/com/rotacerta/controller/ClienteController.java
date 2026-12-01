package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TurnoEntrega;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

// Tela do cliente: confirma presenca com observacao ou reagenda evitando viagem perdida
public class ClienteController {

    @FXML private HBox cardCabecalhoCliente;
    @FXML private Label lblNomeCliente;
    @FXML private Label lblEnderecoCliente;
    @FXML private Label lblLojasVinculadas;
    @FXML private Label lblCodigoVinculoCliente;
    @FXML private Button btnCopiarCodigoCliente;
    @FXML private Label lblResumoPedidosCliente;
    @FXML private VBox boxListaEncomendasCliente;

    private SessaoService sessaoService = SessaoService.getInstance();
    private Cliente clienteLogado;

    @FXML
    public void initialize() {
        clienteLogado = sessaoService.getClienteLogado();
        if (clienteLogado == null) {
            throw new IllegalStateException("Tela Minhas Entregas exige perfil CLIENTE.");
        }

        EstiloUi.aplicarPainelBranco(cardCabecalhoCliente);
        EstiloUi.estilizarPillCodigo(lblCodigoVinculoCliente);
        EstiloUi.aplicarBotaoSecundario(btnCopiarCodigoCliente);
        EstiloUi.estilizarBadge(lblResumoPedidosCliente, "#DBEAFE", "#1E40AF");

        lblNomeCliente.setText("Olá, " + clienteLogado.getNome());
        lblEnderecoCliente.setText("Endereço: " + clienteLogado.getEnderecoCompleto()
                + " • Tel: " + clienteLogado.getTelefone());
        lblCodigoVinculoCliente.setText(clienteLogado.getCodigoVinculo());

        StringBuilder nomesLojas = new StringBuilder();
        for (String empId : clienteLogado.getEmpresasVinculadasIds()) {
            if (nomesLojas.length() > 0) {
                nomesLojas.append(", ");
            }
            Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            nomesLojas.append(emp != null ? emp.getNome() : empId);
        }

        lblLojasVinculadas.setText(nomesLojas.length() == 0
                ? "Lojas cadastradas: nenhuma ainda (informe seu código " + clienteLogado.getCodigoVinculo() + ")"
                : "Lojas em que está cadastrado: " + nomesLojas);

        renderizarEncomendas();
    }

    @FXML
    private void onCopiarCodigoVinculo() {
        ClipboardContent content = new ClipboardContent();
        content.putString(clienteLogado.getCodigoVinculo());
        Clipboard.getSystemClipboard().setContent(content);
        MainController.notificar("Código " + clienteLogado.getCodigoVinculo() + " copiado!",
                MainController.TipoToast.INFO);
    }

    private void renderizarEncomendas() {
        ArrayList<Encomenda> minhas = sessaoService.getEncomendaService().listarPorCliente(clienteLogado.getId());
        lblResumoPedidosCliente.setText(minhas.size() + (minhas.size() == 1 ? " pedido" : " pedidos"));

        boxListaEncomendasCliente.getChildren().clear();
        if (minhas.isEmpty()) {
            VBox vazioCard = new VBox(8);
            vazioCard.setPadding(new Insets(14));
            EstiloUi.aplicarPainelBranco(vazioCard);

            Label lblVazio = new Label(
                    "Você ainda não possui entregas. Informe seu código " + clienteLogado.getCodigoVinculo()
                            + " às lojas onde deseja comprar.");
            lblVazio.setTextFill(Color.web("#4B5563"));
            lblVazio.setFont(Font.font("System", 12.5));
            lblVazio.setWrapText(true);
            vazioCard.getChildren().add(lblVazio);
            boxListaEncomendasCliente.getChildren().add(vazioCard);
            return;
        }

        for (Encomenda enc : minhas) {
            boxListaEncomendasCliente.getChildren().add(criarCardPedido(enc));
        }
    }

    private VBox criarCardPedido(Encomenda enc) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(14));
        EstiloUi.aplicarPainelBranco(card);

        Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(enc.getEmpresaId());
        String nomeEmpresa = emp != null ? emp.getNome() : "Loja local";

        Label lblNome = new Label(enc.getNome());
        lblNome.setFont(Font.font("System", FontWeight.BOLD, 14.5));
        lblNome.setTextFill(Color.web("#111827"));

        Label lblOrigem = new Label("Loja: " + nomeEmpresa + " • Previsão: " + enc.getAgendamentoResumo());
        lblOrigem.setTextFill(Color.web("#1F2937"));
        lblOrigem.setFont(Font.font("System", FontWeight.BOLD, 12));

        VBox infoEsq = new VBox(3, lblNome, lblOrigem);
        HBox.setHgrow(infoEsq, Priority.ALWAYS);

        Button btnHistorico = new Button("Histórico");
        EstiloUi.aplicarBotaoSecundario(btnHistorico);
        btnHistorico.setOnAction(e -> EstiloUi.mostrarHistorico(enc));

        Label badgeStatus = EstiloUi.criarBadgeStatus(enc.getStatus());

        HBox topo = new HBox(10, infoEsq, btnHistorico, badgeStatus);
        topo.setAlignment(Pos.CENTER_LEFT);

        if (!enc.getObservacaoRecebimento().isBlank()) {
            Label lblObs = new Label("Observação registrada: " + enc.getObservacaoRecebimento());
            lblObs.setTextFill(Color.web("#4B5563"));
            lblObs.setFont(Font.font("System", 12));
            card.getChildren().addAll(topo, lblObs);
        } else {
            card.getChildren().add(topo);
        }

        // Linha do codigo de confirmacao na entrega
        Label lblRotuloCodigo = new Label("Código de entrega (informar ao entregador):");
        lblRotuloCodigo.setFont(Font.font("System", FontWeight.BOLD, 11.5));
        lblRotuloCodigo.setTextFill(Color.web("#4B5563"));

        Label lblCodigo = new Label(enc.getCodigoEntrega());
        lblCodigo.setFont(Font.font("Monospaced", FontWeight.BOLD, 17));
        lblCodigo.setTextFill(Color.web("#1D3557"));

        Button btnCopiar = new Button("Copiar");
        EstiloUi.aplicarBotaoSecundario(btnCopiar);
        btnCopiar.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(enc.getCodigoEntrega());
            Clipboard.getSystemClipboard().setContent(content);
            MainController.notificar("Código " + enc.getCodigoEntrega() + " copiado!",
                    MainController.TipoToast.INFO);
        });

        HBox linhaCodigo = new HBox(10, lblCodigo, btnCopiar);
        linhaCodigo.setAlignment(Pos.CENTER_LEFT);
        VBox boxCodigo = new VBox(3, lblRotuloCodigo, linhaCodigo);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox rodape = new HBox(12, boxCodigo, spacer);
        rodape.setAlignment(Pos.CENTER_LEFT);

        boolean podeConfirmarOuReagendar = enc.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO
                || enc.getStatus() == StatusEntrega.REAGENDADA
                || enc.getStatus() == StatusEntrega.TENTATIVA_FRUSTRADA;

        if (podeConfirmarOuReagendar) {
            TextField txtObs = new TextField(enc.getObservacaoRecebimento());
            txtObs.setPromptText("Opcional: Ex. Deixar na portaria / João vai receber");
            txtObs.setPrefWidth(260);

            Button btnConfirmar = new Button("Confirmar Presença");
            EstiloUi.aplicarBotaoVerde(btnConfirmar);
            btnConfirmar.setOnAction(e -> {
                sessaoService.getEncomendaService().confirmarPresencaCliente(enc.getId(), txtObs.getText());
                renderizarEncomendas();
                MainController.notificar(
                        "Presença confirmada para " + enc.getCodigoEntrega() + " (" + enc.getAgendamentoResumo() + ")!",
                        MainController.TipoToast.SUCESSO);
            });

            Button btnReagendar = new Button("Não Estarei / Reagendar");
            EstiloUi.aplicarBotaoAmbar(btnReagendar);
            btnReagendar.setOnAction(e -> abrirDialogoReagendamento(enc));

            VBox acoesCliente = new VBox(6, txtObs, new HBox(8, btnConfirmar, btnReagendar));
            acoesCliente.setAlignment(Pos.CENTER_RIGHT);
            rodape.getChildren().add(acoesCliente);
        } else if (enc.getStatus() == StatusEntrega.CONFIRMADA) {
            Button btnAlterar = new Button("Avisar Imprevisto / Reagendar");
            EstiloUi.aplicarBotaoAmbar(btnAlterar);
            btnAlterar.setOnAction(e -> abrirDialogoReagendamento(enc));
            rodape.getChildren().addAll(
                    EstiloUi.criarBadge("Presença confirmada! Aguardando saída.", "#DCFCE7", "#166534"),
                    btnAlterar);
        } else if (enc.getStatus() == StatusEntrega.EM_ROTA) {
            String nomeEnt = "Entregador";
            if (enc.getEntregadorId() != null) {
                Entregador ent = sessaoService.getUsuarioService().buscarEntregadorPorId(enc.getEntregadorId());
                if (ent != null) {
                    nomeEnt = ent.getNome();
                }
            }
            Label lblEmRota = new Label("Em rota com: " + nomeEnt + "\nInforme o código ao receber.");
            lblEmRota.setFont(Font.font("System", FontWeight.BOLD, 12));
            lblEmRota.setTextFill(Color.web("#1E3A8A"));
            rodape.getChildren().add(lblEmRota);
        } else {
            rodape.getChildren().add(EstiloUi.criarBadge("Entrega concluída com sucesso.", "#E2E8F0", "#334155"));
        }

        card.getChildren().addAll(new Separator(), rodape);
        return card;
    }

    private void abrirDialogoReagendamento(Encomenda enc) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reagendar Entrega");
        dialog.setHeaderText("Avise antes da saída do entregador e escolha outra data ou turno.\n"
                + "Pedido: [" + enc.getCodigoEntrega() + "] " + enc.getNome());

        ButtonType btnSalvar = new ButtonType("Salvar Reagendamento", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvar, btnCancelar);

        DatePicker dpNovaData = new DatePicker(enc.getDataPrevista());
        ComboBox<TurnoEntrega> cmbNovoTurno = new ComboBox<>();
        cmbNovoTurno.getItems().setAll(TurnoEntrega.values());
        TurnoEntrega sugestao = enc.getTurno() == TurnoEntrega.MANHA ? TurnoEntrega.TARDE : TurnoEntrega.MANHA;
        cmbNovoTurno.setValue(sugestao);

        TextField txtMotivo = new TextField();
        txtMotivo.setPromptText("Ex: Estarei no trabalho nesse horário");
        txtMotivo.setPrefWidth(260);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, new Label("Nova Data:"), dpNovaData);
        grid.addRow(1, new Label("Novo Turno:"), cmbNovoTurno);
        grid.addRow(2, new Label("Motivo / Obs:"), txtMotivo);

        dialog.getDialogPane().setContent(grid);

        Button btnOk = (Button) dialog.getDialogPane().lookupButton(btnSalvar);
        EstiloUi.aplicarBotaoAmbar(btnOk);
        Button btnCancel = (Button) dialog.getDialogPane().lookupButton(btnCancelar);
        EstiloUi.aplicarBotaoSecundario(btnCancel);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == btnSalvar) {
            LocalDate novaData = dpNovaData.getValue() != null ? dpNovaData.getValue() : LocalDate.now();
            TurnoEntrega novoTurno = cmbNovoTurno.getValue() != null ? cmbNovoTurno.getValue() : TurnoEntrega.TARDE;
            sessaoService.getEncomendaService().reagendarPeloCliente(
                    enc.getId(), novaData, novoTurno, txtMotivo.getText());
            renderizarEncomendas();
            MainController.notificar(
                    "Reagendamento registrado para " + enc.getCodigoEntrega()
                            + "! 1 deslocamento desnecessário foi evitado.",
                    MainController.TipoToast.SUCESSO);
        }
    }
}
