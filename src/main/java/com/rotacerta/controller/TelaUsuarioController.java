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
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;

// Tela 02 (Cliente): Pedidos ativos, disponibilidade, reagendamento, autorizados e historico
public class TelaUsuarioController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo, boxNotificacoes;
    @FXML private VBox cardLista, cardDetalhes, boxCodigo, cardFormAut;
    @FXML private Label lblTituloTopo, lblNomeUsuario, lblNotificacoes, lblDetTitulo, lblDetStatus, lblCodigo, lblDetInfo;
    @FXML private Button btnAtualizar, btnSair, btnDisponivel, btnIndisponivel, btnPendente, btnReagendar, btnSalvarAut, btnExcluirAut;
    @FXML private ListView<Pedido> listaPedidos;
    @FXML private DatePicker dpNovaData;
    @FXML private ComboBox<String> cbNovoHorario;
    @FXML private TextField txtMotivoReag, txtAutNome, txtAutRel, txtAutDoc, txtAutTel;
    @FXML private TableView<PessoaAutorizada> tabelaAutorizados;
    @FXML private TableColumn<PessoaAutorizada, String> colAutNome, colAutRel, colAutDoc, colAutTel;
    @FXML private TableView<Pedido> tabelaHistorico;
    @FXML private TableColumn<Pedido, String> colHistCod, colHistDesc, colHistData, colHistStatus, colHistObs;

    private SessaoSistema sessao;
    private Cliente cliente;
    private Pedido pedidoAtual;
    private PessoaAutorizada pessoaEdicao;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Cliente) cliente = (Cliente) sessao.getUsuarioLogado();

        EstiloUi.fundo(raizPane, EstiloUi.FUNDO, 0);
        EstiloUi.fundo(barraTopo, EstiloUi.TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeUsuario.setTextFill(Color.web("#CBD5E1"));
        EstiloUi.cartao(boxNotificacoes, Color.web("#FEF3C7"), Color.web("#F59E0B"));
        EstiloUi.cartao(cardLista);
        EstiloUi.cartao(cardDetalhes);
        EstiloUi.cartao(boxCodigo, Color.web("#EFF6FF"), Color.web("#93C5FD"));
        lblCodigo.setTextFill(EstiloUi.AZUL);
        EstiloUi.cartao(cardFormAut);

        EstiloUi.botao(btnAtualizar, EstiloUi.CINZA);
        EstiloUi.botao(btnSair, EstiloUi.VERMELHO);
        EstiloUi.botao(btnDisponivel, EstiloUi.VERDE);
        EstiloUi.botao(btnIndisponivel, EstiloUi.LARANJA);
        EstiloUi.botao(btnPendente, EstiloUi.CINZA);
        EstiloUi.botao(btnReagendar, EstiloUi.AZUL);
        EstiloUi.botao(btnSalvarAut, EstiloUi.VERDE);
        EstiloUi.botao(btnExcluirAut, EstiloUi.VERMELHO);

        cbNovoHorario.getItems().addAll("08:00 - 12:00", "14:00 - 18:00", "18:00 - 20:00");
        cbNovoHorario.getSelectionModel().select("14:00 - 18:00");
        dpNovaData.setValue(LocalDate.now().plusDays(1));

        listaPedidos.getSelectionModel().selectedItemProperty().addListener((o, a, p) -> mostrarPedido(p));

        colAutNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNome()));
        colAutRel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getParentesco()));
        colAutDoc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDocumento()));
        colAutTel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelefone()));
        tabelaAutorizados.getSelectionModel().selectedItemProperty().addListener((o, a, pa) -> {
            if (pa != null) {
                pessoaEdicao = pa;
                txtAutNome.setText(pa.getNome());
                txtAutRel.setText(pa.getParentesco());
                txtAutDoc.setText(pa.getDocumento());
                txtAutTel.setText(pa.getTelefone());
            }
        });

        colHistCod.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigoConfirmacao()));
        colHistDesc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescricao()));
        colHistData.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDataHorarioResumo()));
        colHistStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().getDescricao()));
        colHistObs.setCellValueFactory(c -> {
            Pedido p = c.getValue();
            if (!p.getRecebidoPor().isBlank()) return new SimpleStringProperty("Recebido por: " + p.getRecebidoPor());
            if (!p.getMotivosInsucesso().isEmpty()) return new SimpleStringProperty("Falha: " + p.getMotivosInsucesso().get(p.getMotivosInsucesso().size() - 1));
            return new SimpleStringProperty(p.isFoiReagendado() ? "Reagendado" : "-");
        });

        carregarDados();
    }

    private void carregarDados() {
        if (cliente == null) return;
        lblNomeUsuario.setText(cliente.getNome() + " • " + cliente.getEndereco());

        ArrayList<String> avisos = sessao.getControlePedido().gerarNotificacoesCliente(cliente.getId());
        lblNotificacoes.setText(avisos.isEmpty() ? "Nenhuma confirmação pendente." : avisos.get(0));

        ArrayList<Pedido> ativos = new ArrayList<>();
        ArrayList<Pedido> historico = new ArrayList<>();
        for (Pedido p : sessao.getControlePedido().listarPorCliente(cliente.getId())) {
            if (p.getStatus() != StatusPedido.ENTREGUE) ativos.add(p);
            if (p.getStatus() == StatusPedido.ENTREGUE || p.getStatus() == StatusPedido.NAO_REALIZADO || p.isFoiReagendado()) {
                historico.add(p);
            }
        }
        listaPedidos.getItems().setAll(ativos);
        tabelaHistorico.getItems().setAll(historico);
        tabelaAutorizados.getItems().setAll(cliente.getPessoasAutorizadas());

        if (!ativos.isEmpty()) {
            listaPedidos.getSelectionModel().selectFirst();
            mostrarPedido(ativos.get(0));
        } else {
            mostrarPedido(null);
        }
    }

    private void mostrarPedido(Pedido p) {
        pedidoAtual = p;
        if (p == null) {
            lblDetTitulo.setText("Nenhum pedido ativo");
            lblDetStatus.setText("-");
            lblCodigo.setText("---");
            lblDetInfo.setText("-");
            return;
        }
        lblDetTitulo.setText(p.getId() + " — " + p.getDescricao());
        EstiloUi.badgeStatus(lblDetStatus, p.getStatus());
        lblCodigo.setText(p.getCodigoConfirmacao());
        String emp = sessao.getControleUsuario().buscarNomePorId(p.getEmpresaId());
        String ent = sessao.getControleUsuario().buscarNomePorId(p.getEntregadorId());
        String extra = p.getSugestaoReagendamentoResumo().isBlank() ? "" : "\nReagendamento pedido: " + p.getSugestaoReagendamentoResumo();
        lblDetInfo.setText("Empresa: " + emp + "\nPrevisão: " + p.getDataHorarioResumo()
                + "\nEndereço: " + p.getEnderecoEntrega() + "\nEntregador: " + ent + extra);
    }

    @FXML
    private void handleVerNotificacoes() {
        ArrayList<String> avisos = sessao.getControlePedido().gerarNotificacoesCliente(cliente.getId());
        EstiloUi.alerta(Alert.AlertType.INFORMATION, "Lembretes",
                avisos.isEmpty() ? "Sem notificações." : String.join("\n\n", avisos));
    }

    @FXML
    private void handleDisponivel() {
        if (pedidoAtual == null) return;
        sessao.getControlePedido().marcarDisponivel(pedidoAtual.getId());
        carregarDados();
    }

    @FXML
    private void handleIndisponivel() {
        if (pedidoAtual == null) return;
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Indisponível");
        d.setHeaderText("Motivo da indisponibilidade (opcional):");
        Optional<String> r = d.showAndWait();
        if (r.isPresent()) {
            sessao.getControlePedido().marcarIndisponivel(pedidoAtual.getId(), r.get());
            carregarDados();
        }
    }

    @FXML
    private void handlePendente() {
        if (pedidoAtual == null) return;
        sessao.getControlePedido().marcarIndefinido(pedidoAtual.getId());
        carregarDados();
    }

    @FXML
    private void handleReagendar() {
        if (pedidoAtual == null) return;
        try {
            sessao.getControlePedido().solicitarReagendamento(
                    pedidoAtual.getId(), dpNovaData.getValue(), cbNovoHorario.getValue(), txtMotivoReag.getText());
            txtMotivoReag.clear();
            carregarDados();
            EstiloUi.alerta(Alert.AlertType.INFORMATION, "Reagendamento", "Solicitação enviada para a empresa.");
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Reagendamento", e.getMessage());
        }
    }

    @FXML
    private void handleSalvarAutorizado() {
        try {
            if (pessoaEdicao == null) {
                sessao.getControleUsuario().adicionarPessoaAutorizada(
                        cliente.getId(), txtAutNome.getText(), txtAutRel.getText(), txtAutDoc.getText(), txtAutTel.getText());
            } else {
                sessao.getControleUsuario().editarPessoaAutorizada(
                        cliente.getId(), pessoaEdicao.getId(), txtAutNome.getText(), txtAutRel.getText(), txtAutDoc.getText(), txtAutTel.getText());
            }
            handleLimparAutorizado();
            carregarDados();
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.WARNING, "Pessoa Autorizada", e.getMessage());
        }
    }

    @FXML
    private void handleLimparAutorizado() {
        pessoaEdicao = null;
        txtAutNome.clear(); txtAutRel.clear(); txtAutDoc.clear(); txtAutTel.clear();
    }

    @FXML
    private void handleExcluirAutorizado() {
        PessoaAutorizada pa = tabelaAutorizados.getSelectionModel().getSelectedItem();
        if (pa == null) return;
        sessao.getControleUsuario().removerPessoaAutorizada(cliente.getId(), pa.getId());
        handleLimparAutorizado();
        carregarDados();
    }

    @FXML private void handleVerHistorico() { EstiloUi.mostrarHistorico(pedidoAtual); }
    @FXML private void handleDetalhesHistorico() { EstiloUi.mostrarHistorico(tabelaHistorico.getSelectionModel().getSelectedItem()); }
    @FXML private void handleAtualizar() { carregarDados(); }

    @FXML
    private void handleSair() {
        sessao.encerrarSessao();
        try { TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaLoginCadastro.fxml"); }
        catch (IOException ignored) {}
    }
}
