package com.rotacerta.controller;

import com.rotacerta.model.Empresa;
import com.rotacerta.util.EstiloUi;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;

// Tela 04 (Empresa - Dashboard): Indicadores de desempenho, motivos de insucesso e desempenho por entregador
public class TelaEmpresaIndicadoresController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private Label lblTituloTopo;
    @FXML private Label lblNomeEmpresa;
    @FXML private Button btnNavPedidos;
    @FXML private Button btnNavIndicadores;
    @FXML private Button btnSair;

    @FXML private ComboBox<String> cbPeriodo;
    @FXML private Button btnAtualizarIndicadores;
    @FXML private Label lblPeriodoInfo;

    @FXML private VBox cardKpiTotal;
    @FXML private Label lblKpiTotal;
    @FXML private Label lblKpiAndamento;

    @FXML private VBox cardKpiConcluidas;
    @FXML private Label lblKpiConcluidasVsFalha;
    @FXML private Label lblKpiDetalheConcluidas;

    @FXML private VBox cardKpiReagendados;
    @FXML private Label lblKpiReagendados;
    @FXML private Label lblKpiDetalheReagendados;

    @FXML private VBox cardKpiTaxa;
    @FXML private Label lblKpiTaxaSucesso;
    @FXML private Label lblKpiDetalheTaxa;

    @FXML private VBox cardMotivos;
    @FXML private TableView<ControlePedido.MotivoFrequencia> tabelaMotivos;
    @FXML private TableColumn<ControlePedido.MotivoFrequencia, String> colMotivoNome;
    @FXML private TableColumn<ControlePedido.MotivoFrequencia, String> colMotivoQtd;

    @FXML private VBox cardDesempenho;
    @FXML private TableView<ControlePedido.DesempenhoEntregador> tabelaDesempenho;
    @FXML private TableColumn<ControlePedido.DesempenhoEntregador, String> colEntNome;
    @FXML private TableColumn<ControlePedido.DesempenhoEntregador, String> colEntTotal;
    @FXML private TableColumn<ControlePedido.DesempenhoEntregador, String> colEntConcluidas;
    @FXML private TableColumn<ControlePedido.DesempenhoEntregador, String> colEntNaoRealizadas;
    @FXML private TableColumn<ControlePedido.DesempenhoEntregador, String> colEntPendentes;
    @FXML private TableColumn<ControlePedido.DesempenhoEntregador, String> colEntTaxa;

    private SessaoSistema sessao;
    private Empresa empresaLogada;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        if (sessao.getUsuarioLogado() instanceof Empresa) {
            empresaLogada = (Empresa) sessao.getUsuarioLogado();
        }
        aplicarVisual();
        configurarTabelas();

        if (empresaLogada != null) {
            lblNomeEmpresa.setText(empresaLogada.getNome() + " • Indicadores Operacionais");
        }

        cbPeriodo.getItems().addAll("Todos os períodos", "Hoje", "Últimos 7 dias", "Últimos 30 dias");
        cbPeriodo.getSelectionModel().selectFirst();
        cbPeriodo.valueProperty().addListener((obs, a, b) -> atualizarIndicadores());

        atualizarIndicadores();
    }

    private void aplicarVisual() {
        EstiloUi.aplicarFundo(raizPane, EstiloUi.FUNDO_GERAL, 0);
        EstiloUi.aplicarFundo(barraTopo, EstiloUi.FUNDO_TOPO, 0);
        lblTituloTopo.setTextFill(Color.WHITE);
        lblNomeEmpresa.setTextFill(Color.web("#CBD5E1"));

        EstiloUi.estilizarBotao(btnNavPedidos, EstiloUi.CINZA_BOTAO, Color.WHITE);
        EstiloUi.estilizarBotao(btnNavIndicadores, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
        EstiloUi.estilizarBotao(btnSair, EstiloUi.VERMELHO_ERRO, Color.WHITE);
        EstiloUi.estilizarBotao(btnAtualizarIndicadores, EstiloUi.AZUL_PRIMARIO, Color.WHITE);

        EstiloUi.aplicarCartao(cardKpiTotal);
        EstiloUi.aplicarCartao(cardKpiConcluidas);
        EstiloUi.aplicarCartao(cardKpiReagendados);
        EstiloUi.aplicarCartao(cardKpiTaxa);
        EstiloUi.aplicarCartao(cardMotivos);
        EstiloUi.aplicarCartao(cardDesempenho);

        lblKpiTotal.setTextFill(EstiloUi.AZUL_PRIMARIO);
        lblKpiConcluidasVsFalha.setTextFill(EstiloUi.TEXTO_ESCURO);
        lblKpiReagendados.setTextFill(Color.web("#6B21A8"));
        lblKpiTaxaSucesso.setTextFill(EstiloUi.VERDE_SUCESSO);
    }

    private void configurarTabelas() {
        colMotivoNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMotivo()));
        colMotivoQtd.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getQuantidade())));

        colEntNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNomeEntregador()));
        colEntTotal.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalAtribuidos())));
        colEntConcluidas.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getConcluidas())));
        colEntNaoRealizadas.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getNaoRealizadas())));
        colEntPendentes.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getPendentes())));
        colEntTaxa.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPercentualFormatado()));
    }

    private void atualizarIndicadores() {
        if (empresaLogada == null) return;
        String periodo = cbPeriodo.getValue();
        lblPeriodoInfo.setText("Período selecionado: " + periodo);

        ControlePedido.ResumoIndicadores resumo = sessao.getControlePedido().calcularIndicadores(
                empresaLogada.getId(),
                periodo,
                sessao.getControleUsuario().listarEntregadores()
        );

        lblKpiTotal.setText(String.valueOf(resumo.getTotalCadastrados()));
        lblKpiAndamento.setText(resumo.getEmAndamento() + " pedido(s) em andamento");

        lblKpiConcluidasVsFalha.setText(resumo.getConcluidas() + " / " + resumo.getNaoRealizadas());
        lblKpiDetalheConcluidas.setText(resumo.getConcluidas() + " concluídas • "
                + resumo.getNaoRealizadas() + " não realizadas");

        lblKpiReagendados.setText(String.valueOf(resumo.getReagendados()));
        lblKpiTaxaSucesso.setText(String.format("%.1f%%", resumo.getPercentualSucesso()));

        tabelaMotivos.getItems().setAll(resumo.getMotivosFrequentes());
        tabelaDesempenho.getItems().setAll(resumo.getDesempenhoEntregadores());
    }

    @FXML
    private void handleAtualizar() {
        atualizarIndicadores();
    }

    @FXML
    private void handleVoltarPedidos() {
        try {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaPedidos.fxml");
        } catch (IOException e) {
            EstiloUi.mostrarAlerta(Alert.AlertType.ERROR, "Erro", "Não foi possível voltar para a tela de pedidos.");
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
