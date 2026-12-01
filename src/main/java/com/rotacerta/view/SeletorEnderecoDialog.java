package com.rotacerta.view;

import com.rotacerta.model.PontoMapa;
import com.rotacerta.service.MapaConquistaData;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Janela simples para buscar um ponto de Vitória da Conquista por nome, bairro ou CEP,
 * ou clicar diretamente no mapa para escolher o endereço.
 */
public final class SeletorEnderecoDialog {

    private SeletorEnderecoDialog() {
    }

    public static Optional<PontoMapa> exibir(String titulo, PontoMapa pontoInicial) {
        Dialog<PontoMapa> dialog = new Dialog<>();
        dialog.setTitle(titulo);
        dialog.setHeaderText("Escolha na lista (por nome, bairro ou CEP) ou clique diretamente no mapa:");

        ButtonType btnConfirmar = new ButtonType("Selecionar Endereço", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(btnConfirmar, btnCancelar);

        AtomicReference<PontoMapa> selecionado = new AtomicReference<>(
                pontoInicial != null ? pontoInicial : MapaConquistaData.getPontosPrincipais().get(0));

        TextField txtBusca = new TextField();
        txtBusca.setPromptText("Ex: Olívia, 45028, Patagônia...");

        ListView<PontoMapa> listaPontos = new ListView<>();
        listaPontos.getItems().setAll(MapaConquistaData.getPontosOrdenados());
        listaPontos.getSelectionModel().select(selecionado.get());
        VBox.setVgrow(listaPontos, Priority.ALWAYS);

        Label lblContador = new Label(listaPontos.getItems().size() + " pontos na cidade");
        lblContador.setFont(Font.font("System", 11.5));

        Label lblBusca = new Label("Filtrar por local, bairro ou CEP:");
        lblBusca.setFont(Font.font("System", FontWeight.BOLD, 12));

        VBox painelLista = new VBox(8, lblBusca, txtBusca, lblContador, listaPontos);
        painelLista.setPrefWidth(330);

        MapaCanvasRenderer mapa = new MapaCanvasRenderer();
        mapa.configurarDados(MapaConquistaData.getGrafo(), null, List.of(), Map.of(), Map.of());
        mapa.setPontoSelecionadoNoMapa(selecionado.get());

        Pane containerMapa = new Pane();
        containerMapa.setPrefSize(500, 420);
        containerMapa.setMinSize(360, 320);
        EstiloUi.aplicarBorda(containerMapa, "#CBD5E1", 4, 1);
        mapa.vincularAoContainer(containerMapa);
        VBox.setVgrow(containerMapa, Priority.ALWAYS);

        Label lblPontoAtual = new Label("Selecionado: " + selecionado.get().toString());
        lblPontoAtual.setFont(Font.font("System", FontWeight.BOLD, 12));
        lblPontoAtual.setWrapText(true);

        Button btnZoomOut = new Button("-");
        EstiloUi.aplicarBotaoSecundario(btnZoomOut);
        btnZoomOut.setOnAction(e -> mapa.aplicarZoomNoCentro(0.77));

        Button btnZoomIn = new Button("+");
        EstiloUi.aplicarBotaoSecundario(btnZoomIn);
        btnZoomIn.setOnAction(e -> mapa.aplicarZoomNoCentro(1.3));

        Button btnReset = new Button("Resetar");
        EstiloUi.aplicarBotaoSecundario(btnReset);
        btnReset.setOnAction(e -> mapa.resetarVisualizacao());

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        HBox barraMapa = new HBox(6,
                new Label("Clique em qualquer região do mapa:"), espaco, btnZoomOut, btnZoomIn, btnReset);
        barraMapa.setAlignment(Pos.CENTER_LEFT);

        VBox painelMapa = new VBox(8, barraMapa, containerMapa, lblPontoAtual);
        HBox.setHgrow(painelMapa, Priority.ALWAYS);

        txtBusca.textProperty().addListener((obs, o, termo) -> {
            List<PontoMapa> filtrados = MapaConquistaData.buscarPontos(termo);
            listaPontos.getItems().setAll(filtrados);
            lblContador.setText(filtrados.size() + " pontos encontrados");
        });

        listaPontos.getSelectionModel().selectedItemProperty().addListener((obs, o, novo) -> {
            if (novo != null) {
                selecionado.set(novo);
                mapa.setPontoSelecionadoNoMapa(novo);
                lblPontoAtual.setText("Selecionado: " + novo.toString());
            }
        });

        mapa.setOnPontoClicado(clicado -> {
            selecionado.set(clicado);
            listaPontos.getSelectionModel().select(clicado);
            lblPontoAtual.setText("Selecionado no mapa: " + clicado.toString());
        });

        HBox root = new HBox(14, painelLista, painelMapa);
        root.setPadding(new Insets(12));
        root.setPrefSize(880, 500);

        dialog.getDialogPane().setContent(root);
        dialog.setResultConverter(bt -> bt == btnConfirmar ? selecionado.get() : null);
        return dialog.showAndWait();
    }
}
