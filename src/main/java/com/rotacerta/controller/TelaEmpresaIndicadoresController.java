package com.rotacerta.controller;

import com.rotacerta.model.Empresa;
import com.rotacerta.util.EstiloUi;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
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

// Tela 04 (Empresa - Dashboard): Indicadores por periodo, motivos de insucesso e desempenho por entregador
public class TelaEmpresaIndicadoresController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private VBox cardTotal, cardConcluidas, cardReagendados, cardTaxa, cardMotivos, cardDesempenho;
    @FXML private Label lblTituloTopo, lblNomeEmpresa, lblTotal, lblAndamento, lblConcluidas, lblReagendados, lblTaxa;
    @FXML private Button btnNavPedidos, btnNavIndicadores, btnSair, btnAtualizar;
    @FXML private ComboBox<String> cbPeriodo;
    @FXML private TableView<IndicadoresResumo.MotivoContagem> tabelaMotivos;
    @FXML private TableColumn<IndicadoresResumo.MotivoContagem, String> colMotivo, colQtd;
    @FXML private TableView<IndicadoresResumo.DesempenhoEntregador> tabelaDesempenho;
    @FXML private TableColumn<IndicadoresResumo.DesempenhoEntregador, String> colEntNome, colEntTotal, colEntOk, colEntFalha, colEntAberto, colEntTaxa;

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
        EstiloUi.cartao(cardTotal); EstiloUi.cartao(cardConcluidas);
        EstiloUi.cartao(cardReagendados); EstiloUi.cartao(cardTaxa);
        EstiloUi.cartao(cardMotivos); EstiloUi.cartao(cardDesempenho);

        EstiloUi.botao(btnNavPedidos, EstiloUi.CINZA);
        EstiloUi.botao(btnNavIndicadores, EstiloUi.AZUL);
        EstiloUi.botao(btnSair, EstiloUi.VERMELHO);
        EstiloUi.botao(btnAtualizar, EstiloUi.AZUL);

        lblTotal.setTextFill(EstiloUi.AZUL);
        lblTaxa.setTextFill(EstiloUi.VERDE);
        if (empresa != null) lblNomeEmpresa.setText(empresa.getNome());

        colMotivo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().motivo));
        colQtd.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().quantidade)));

        colEntNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nome));
        colEntTotal.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().total)));
        colEntOk.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().concluidas)));
        colEntFalha.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().naoRealizadas)));
        colEntAberto.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().pendentes)));
        colEntTaxa.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.1f%%", c.getValue().taxa)));

        cbPeriodo.getItems().addAll("Todos os períodos", "Hoje", "Últimos 7 dias", "Últimos 30 dias");
        cbPeriodo.getSelectionModel().selectFirst();
        cbPeriodo.valueProperty().addListener((o, a, b) -> atualizar());
        atualizar();
    }

    private void atualizar() {
        if (empresa == null) return;
        IndicadoresResumo r = IndicadoresResumo.calcular(
                sessao.getControlePedido().listarPorEmpresa(empresa.getId()),
                cbPeriodo.getValue(),
                sessao.getControleUsuario().listarEntregadores());

        lblTotal.setText(String.valueOf(r.totalCadastrados));
        lblAndamento.setText(r.emAndamento + " em andamento");
        lblConcluidas.setText(r.concluidas + " / " + r.naoRealizadas);
        lblReagendados.setText(String.valueOf(r.reagendados));
        lblTaxa.setText(String.format("%.1f%%", r.percentualSucesso));
        tabelaMotivos.getItems().setAll(r.motivos);
        tabelaDesempenho.getItems().setAll(r.entregadores);
    }

    @FXML private void handleAtualizar() { atualizar(); }

    @FXML
    private void handleVoltarPedidos() {
        try { TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaPedidos.fxml"); }
        catch (IOException ignored) {}
    }

    @FXML
    private void handleSair() {
        sessao.encerrarSessao();
        try { TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaLoginCadastro.fxml"); }
        catch (IOException ignored) {}
    }
}
