package com.rotacerta.view;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.service.SessaoSistema;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

public class TelaUsuarioController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private VBox cardLista, cardDetalhes, boxCodigo, cardFormAut;
    @FXML private Label lblTituloTopo, lblNomeUsuario, lblDetTitulo, lblDetStatus, lblCodigo, lblDetInfo;
    @FXML private Button btnEmpresas, btnSair, btnDisponivel, btnIndisponivel, btnSalvarAut, btnExcluirAut;
    @FXML private ListView<Pedido> listaPedidos;
    @FXML private TextField txtAutNome, txtAutRel, txtAutDoc, txtAutTel;
    @FXML private TableView<PessoaAutorizada> tabelaAutorizados;
    @FXML private TableColumn<PessoaAutorizada, String> colAutNome, colAutRel, colAutDoc, colAutTel;
    @FXML private TableView<Pedido> tabelaHistorico;
    @FXML private TableColumn<Pedido, String> colHistCod, colHistDesc, colHistData, colHistStatus, colHistObs;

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

        EstiloUi.fundo(raizPane, EstiloUi.FUNDO, 0);
        EstiloUi.fundo(barraTopo, EstiloUi.TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeUsuario.setTextFill(Color.web("#CBD5E1"));
        EstiloUi.cartao(cardLista);
        EstiloUi.cartao(cardDetalhes);
        EstiloUi.cartao(boxCodigo, Color.web("#EFF6FF"), Color.web("#EFF6FF"));
        EstiloUi.cartao(cardFormAut);

        EstiloUi.botao(btnEmpresas, EstiloUi.AZUL);
        EstiloUi.botao(btnSair, EstiloUi.VERMELHO);
        EstiloUi.botao(btnDisponivel, EstiloUi.VERDE);
        EstiloUi.botao(btnIndisponivel, EstiloUi.LARANJA);
        EstiloUi.botao(btnSalvarAut, EstiloUi.VERDE);
        EstiloUi.botao(btnExcluirAut, EstiloUi.VERMELHO);

        listaPedidos.getSelectionModel().selectedItemProperty().addListener((obs, antigo, pedido) -> mostrarPedido(pedido));

        colAutNome.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getNome()));
        colAutRel.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getParentesco()));
        colAutDoc.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getDocumento()));
        colAutTel.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getTelefone()));

        tabelaAutorizados.getSelectionModel().selectedItemProperty().addListener((obs, antiga, pessoa) -> {
            if (pessoa != null) {
                pessoaEmEdicao = pessoa;
                txtAutNome.setText(pessoa.getNome());
                txtAutRel.setText(pessoa.getParentesco());
                txtAutDoc.setText(pessoa.getDocumento());
                txtAutTel.setText(pessoa.getTelefone());
            }
        });

        colHistCod.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getCodigoConfirmacao()));
        colHistDesc.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getDescricao()));
        colHistData.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getDataHorarioResumo()));
        colHistStatus.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().getStatus().getDescricao()));
        colHistObs.setCellValueFactory(celula -> {
            Pedido pedido = celula.getValue();
            if (!pedido.getRecebidoPor().isBlank()) return new SimpleStringProperty("Recebido por: " + pedido.getRecebidoPor());
            if (!pedido.getMotivosInsucesso().isEmpty()) {
                return new SimpleStringProperty("Falha: " + pedido.getMotivosInsucesso().get(pedido.getMotivosInsucesso().size() - 1));
            }
            return new SimpleStringProperty(pedido.isFoiReagendado() ? "Reagendado" : "-");
        });

        carregarDados();
    }

    private void carregarDados() {
        if (clienteLogado == null) return;
        lblNomeUsuario.setText(clienteLogado.getNome() + " (" + clienteLogado.getId() + ") - " + clienteLogado.getEndereco());

        ArrayList<Pedido> ativos = new ArrayList<>();
        ArrayList<Pedido> historico = new ArrayList<>();
        for (Pedido pedido : sessao.getControlePedido().listarPorCliente(clienteLogado.getId())) {
            if (pedido.getStatus() != StatusPedido.ENTREGUE) {
                ativos.add(pedido);
            }
            if (pedido.getStatus() == StatusPedido.ENTREGUE || pedido.getStatus() == StatusPedido.NAO_REALIZADO || pedido.isFoiReagendado()) {
                historico.add(pedido);
            }
        }
        listaPedidos.getItems().setAll(ativos);
        tabelaHistorico.getItems().setAll(historico);
        tabelaAutorizados.getItems().setAll(clienteLogado.getPessoasAutorizadas());

        if (!ativos.isEmpty()) {
            listaPedidos.getSelectionModel().selectFirst();
            mostrarPedido(ativos.get(0));
        } else {
            mostrarPedido(null);
        }
    }

    private void mostrarPedido(Pedido pedido) {
        pedidoSelecionado = pedido;
        boolean semPedido = (pedido == null);
        btnDisponivel.setDisable(semPedido);
        btnIndisponivel.setDisable(semPedido);

        if (semPedido) {
            lblDetTitulo.setText("Nenhum pedido ativo");
            lblDetStatus.setText("-");
            lblCodigo.setText("---");
            lblDetInfo.setText("-");
            return;
        }
        lblDetTitulo.setText(pedido.getId() + " - " + pedido.getDescricao());
        EstiloUi.badgeStatus(lblDetStatus, pedido.getStatus());
        lblCodigo.setText(pedido.getCodigoConfirmacao());

        String nomeEmpresa = sessao.getControleUsuario().buscarNomePorId(pedido.getEmpresaId());
        String nomeEntregador = sessao.getControleUsuario().buscarNomePorId(pedido.getEntregadorId());
        String reagendamento = pedido.getSugestaoReagendamentoResumo().isBlank()
                ? "" : "\nReagendamento solicitado: " + pedido.getSugestaoReagendamentoResumo();
        lblDetInfo.setText("Empresa: " + nomeEmpresa + "\nPrevisão: " + pedido.getDataHorarioResumo()
                + "\nEndereço: " + pedido.getEnderecoEntrega() + "\nEntregador: " + nomeEntregador + reagendamento);
    }

    @FXML
    private void handleDisponivel() {
        if (pedidoSelecionado == null) return;
        try {
            sessao.getControlePedido().marcarDisponivel(pedidoSelecionado.getId());
            carregarDados();
        } catch (IllegalArgumentException | IllegalStateException erro) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Aviso", erro.getMessage());
        }
    }

    @FXML
    private void handleIndisponivel() {
        if (pedidoSelecionado == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Informar Indisponibilidade");
        dialog.setHeaderText("Informe o motivo e escolha uma nova data para reagendar");
        ButtonType btnConfirmar = new ButtonType("Confirmar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnConfirmar, ButtonType.CANCEL);

        ComboBox<String> comboMotivo = new ComboBox<>();
        comboMotivo.getItems().addAll(
                "Não estarei em casa no horário",
                "Estarei no trabalho ou aula",
                "Viagem ou compromisso fora",
                "Ninguém disponível para receber",
                "Imprevisto pessoal",
                "Outro motivo"
        );
        comboMotivo.getSelectionModel().selectFirst();
        comboMotivo.setMaxWidth(Double.MAX_VALUE);

        TextField campoOutro = new TextField();
        campoOutro.setPromptText("Digite o outro motivo...");
        campoOutro.setDisable(true);
        comboMotivo.valueProperty().addListener((obs, antigo, selecionado) -> {
            boolean outro = "Outro motivo".equals(selecionado);
            campoOutro.setDisable(!outro);
            if (!outro) campoOutro.clear();
        });

        CheckBox checkReagendar = new CheckBox("Solicitar reagendamento para nova data");
        checkReagendar.setSelected(true);

        DatePicker campoNovaData = new DatePicker(LocalDate.now().plusDays(1));
        ComboBox<String> comboHorario = new ComboBox<>();
        comboHorario.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        comboHorario.getSelectionModel().select("14:00 - 18:00");

        checkReagendar.selectedProperty().addListener((obs, antigo, marcado) -> {
            campoNovaData.setDisable(!marcado);
            comboHorario.setDisable(!marcado);
        });

        VBox conteudo = new VBox(8,
                new Label("Motivo da indisponibilidade:"),
                comboMotivo,
                campoOutro,
                new Separator(),
                checkReagendar,
                new Label("Nova data e horário:"),
                new HBox(8, campoNovaData, comboHorario)
        );
        conteudo.setPadding(new Insets(12));
        conteudo.setPrefWidth(420);
        dialog.getDialogPane().setContent(conteudo);

        Optional<ButtonType> resposta = dialog.showAndWait();
        if (resposta.isPresent() && resposta.get() == btnConfirmar) {
            String motivo = "Outro motivo".equals(comboMotivo.getValue()) ? campoOutro.getText() : comboMotivo.getValue();
            LocalDate novaData = checkReagendar.isSelected() ? campoNovaData.getValue() : null;
            String novoHorario = checkReagendar.isSelected() ? comboHorario.getValue() : null;
            try {
                sessao.getControlePedido().registrarIndisponivel(pedidoSelecionado.getId(), motivo, novaData, novoHorario);
                carregarDados();
            } catch (IllegalArgumentException | IllegalStateException erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Indisponível", erro.getMessage());
            }
        }
    }

    @FXML
    private void handleSalvarAutorizado() {
        if (clienteLogado == null) return;
        try {
            if (pessoaEmEdicao == null) {
                sessao.getControleUsuario().adicionarPessoaAutorizada(
                        clienteLogado.getId(), txtAutNome.getText(), txtAutRel.getText(), txtAutDoc.getText(), txtAutTel.getText());
            } else {
                sessao.getControleUsuario().editarPessoaAutorizada(
                        clienteLogado.getId(), pessoaEmEdicao.getId(), txtAutNome.getText(), txtAutRel.getText(), txtAutDoc.getText(), txtAutTel.getText());
            }
            handleLimparAutorizado();
            carregarDados();
        } catch (IllegalArgumentException | IllegalStateException erro) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Pessoa Autorizada", erro.getMessage());
        }
    }

    @FXML
    private void handleLimparAutorizado() {
        pessoaEmEdicao = null;
        txtAutNome.clear();
        txtAutRel.clear();
        txtAutDoc.clear();
        txtAutTel.clear();
    }

    @FXML
    private void handleExcluirAutorizado() {
        if (clienteLogado == null) return;
        PessoaAutorizada pessoa = tabelaAutorizados.getSelectionModel().getSelectedItem();
        if (pessoa == null) return;
        sessao.getControleUsuario().removerPessoaAutorizada(clienteLogado.getId(), pessoa.getId());
        handleLimparAutorizado();
        carregarDados();
    }

    @FXML
    private void handleVerHistorico() {
        EstiloUi.mostrarHistorico(pedidoSelecionado, true);
    }

    @FXML
    private void handleDetalhesHistorico() {
        EstiloUi.mostrarHistorico(tabelaHistorico.getSelectionModel().getSelectedItem(), true);
    }

    @FXML
    private void handleMinhasEmpresas() {
        if (clienteLogado == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Minhas Empresas");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Label lblMeuCodigo = new Label("Seu código de cliente: " + clienteLogado.getId());
        ListView<Empresa> listaEmpresas = new ListView<>();
        listaEmpresas.setPrefHeight(180);
        listaEmpresas.getItems().setAll(sessao.getControleUsuario().listarEmpresasDoCliente(clienteLogado.getId()));

        TextField campoCodigo = new TextField();
        campoCodigo.setPromptText("Código da empresa (ex: EMP-1)");
        HBox.setHgrow(campoCodigo, Priority.ALWAYS);

        Button btnEntrarEmpresa = new Button("Entrar na Empresa");
        btnEntrarEmpresa.setOnAction(evento -> {
            try {
                Empresa empresa = sessao.getControleUsuario().vincularClienteNaEmpresaPorCodigo(
                        clienteLogado.getId(), campoCodigo.getText());
                campoCodigo.clear();
                listaEmpresas.getItems().setAll(sessao.getControleUsuario().listarEmpresasDoCliente(clienteLogado.getId()));
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Empresa Vinculada",
                        "Você entrou na base da empresa " + empresa.getNome() + " (" + empresa.getId() + ").");
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Minhas Empresas", erro.getMessage());
            }
        });

        VBox conteudo = new VBox(8,
                lblMeuCodigo,
                new Label("Empresas em que você está cadastrado:"),
                listaEmpresas,
                new Separator(),
                new Label("Entrar em uma nova empresa pelo código:"),
                new HBox(6, campoCodigo, btnEntrarEmpresa));
        conteudo.setPadding(new Insets(12));
        conteudo.setPrefWidth(460);
        dialog.getDialogPane().setContent(conteudo);
        dialog.showAndWait();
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