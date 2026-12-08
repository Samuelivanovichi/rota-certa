package com.rotacerta.view;

import com.rotacerta.model.Empresa;
import com.rotacerta.service.IndicadoresResumo;
import com.rotacerta.service.SessaoSistema;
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

public class TelaEmpresaIndicadoresController {
    @FXML private BorderPane raizPane;
    @FXML private HBox barraTopo;
    @FXML private VBox cardTotal, cardConcluidas, cardReagendados, cardTaxa, cardMotivos, cardDesempenho;
    @FXML private Label lblTituloTopo, lblNomeEmpresa, lblTotal, lblAndamento, lblConcluidas, lblReagendados, lblTaxa;
    @FXML private Button btnNavPedidos, btnNavIndicadores, btnCadastros, btnSair, btnAtualizar;
    @FXML private ComboBox<String> cbPeriodo;
    @FXML private TableView<IndicadoresResumo.MotivoContagem> tabelaMotivos;
    @FXML private TableColumn<IndicadoresResumo.MotivoContagem, String> colMotivo, colQtd;
    @FXML private TableView<IndicadoresResumo.DesempenhoEntregador> tabelaDesempenho;
    @FXML private TableColumn<IndicadoresResumo.DesempenhoEntregador, String> colEntNome, colEntTotal, colEntOk, colEntFalha, colEntAberto, colEntTaxa;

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
        EstiloUi.cartao(cardTotal);
        EstiloUi.cartao(cardConcluidas);
        EstiloUi.cartao(cardReagendados);
        EstiloUi.cartao(cardTaxa);
        EstiloUi.cartao(cardMotivos);
        EstiloUi.cartao(cardDesempenho);

        EstiloUi.botao(btnNavPedidos, EstiloUi.CINZA);
        EstiloUi.botao(btnNavIndicadores, EstiloUi.AZUL);
        EstiloUi.botao(btnCadastros, EstiloUi.CINZA);
        EstiloUi.botao(btnSair, EstiloUi.VERMELHO);
        EstiloUi.botao(btnAtualizar, EstiloUi.AZUL);

        lblTotal.setTextFill(EstiloUi.AZUL);
        lblTaxa.setTextFill(EstiloUi.VERDE);
        if (empresaLogada != null) {
            lblNomeEmpresa.setText(empresaLogada.getNome() + " - " + empresaLogada.getEndereco());
        }

        colMotivo.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().motivo));
        colQtd.setCellValueFactory(celula -> new SimpleStringProperty(String.valueOf(celula.getValue().quantidade)));

        colEntNome.setCellValueFactory(celula -> new SimpleStringProperty(celula.getValue().nome));
        colEntTotal.setCellValueFactory(celula -> new SimpleStringProperty(String.valueOf(celula.getValue().total)));
        colEntOk.setCellValueFactory(celula -> new SimpleStringProperty(String.valueOf(celula.getValue().concluidas)));
        colEntFalha.setCellValueFactory(celula -> new SimpleStringProperty(String.valueOf(celula.getValue().naoRealizadas)));
        colEntAberto.setCellValueFactory(celula -> new SimpleStringProperty(String.valueOf(celula.getValue().pendentes)));
        colEntTaxa.setCellValueFactory(celula -> new SimpleStringProperty(String.format("%.1f%%", celula.getValue().taxa)));

        cbPeriodo.getItems().addAll("Todos os períodos", "Hoje", "Últimos 7 dias", "Últimos 30 dias");
        cbPeriodo.getSelectionModel().selectFirst();
        cbPeriodo.valueProperty().addListener((obs, antigo, novo) -> atualizar());
        atualizar();
    }

    private void atualizar() {
        if (empresaLogada == null) return;
        IndicadoresResumo resumo = IndicadoresResumo.calcular(
                sessao.getControlePedido().listarPorEmpresa(empresaLogada.getId()),
                cbPeriodo.getValue(),
                sessao.getControleUsuario().listarEntregadores());

        lblTotal.setText(String.valueOf(resumo.totalCadastrados));
        lblAndamento.setText(resumo.emAndamento + " em andamento");
        lblConcluidas.setText(resumo.concluidas + " / " + resumo.naoRealizadas);
        lblReagendados.setText(String.valueOf(resumo.reagendados));
        lblTaxa.setText(String.format("%.1f%%", resumo.percentualSucesso));
        tabelaMotivos.getItems().setAll(resumo.motivos);
        tabelaDesempenho.getItems().setAll(resumo.entregadores);
    }

    @FXML
    private void handleGerenciarCadastros() {
        ModalCadastrosView.abrir(sessao, () -> atualizar());
    }

    @FXML
    private void handleAtualizar() {
        atualizar();
    }

    @FXML
    private void handleVoltarPedidos() {
        try {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaPedidos.fxml");
        } catch (IOException erro) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro de Navegação", "Não foi possível voltar para pedidos: " + erro.getMessage());
        }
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