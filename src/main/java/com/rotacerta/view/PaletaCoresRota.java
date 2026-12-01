package com.rotacerta.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;

/**
 * Paleta fixa de 10 cores para as rotas dos entregadores e prévia visual sem CSS.
 */
public final class PaletaCoresRota {

    public static class OpcaoCor {
        private final String nome;
        private final String hex;

        public OpcaoCor(String nome, String hex) {
            this.nome = nome;
            this.hex = hex;
        }

        public String getNome() {
            return nome;
        }

        public String getHex() {
            return hex;
        }

        @Override
        public String toString() {
            return nome + " (" + hex + ")";
        }
    }

    public static final List<OpcaoCor> CORES = List.of(
            new OpcaoCor("Azul Cobalto", "#2563EB"),
            new OpcaoCor("Verde Pinho", "#15803D"),
            new OpcaoCor("Roxo Ametista", "#7E22CE"),
            new OpcaoCor("Laranja Terracota", "#EA580C"),
            new OpcaoCor("Vermelho Carmesim", "#DC2626"),
            new OpcaoCor("Turquesa", "#0891B2"),
            new OpcaoCor("Rosa Magenta", "#DB2777"),
            new OpcaoCor("Âmbar Dourado", "#D97706"),
            new OpcaoCor("Índigo", "#4338CA"),
            new OpcaoCor("Verde Oliva", "#4D7C0F"));

    private PaletaCoresRota() {
    }

    public static void configurarCombo(ComboBox<OpcaoCor> combo) {
        combo.getItems().setAll(CORES);
        combo.setCellFactory(list -> criarCelula());
        combo.setButtonCell(criarCelula());
        combo.setValue(CORES.get(0));
    }

    private static ListCell<OpcaoCor> criarCelula() {
        return new ListCell<>() {
            @Override
            protected void updateItem(OpcaoCor item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Circle dot = new Circle(6, Color.web(item.getHex()));
                    dot.setStroke(Color.web("#94A3B8"));
                    dot.setStrokeWidth(1.0);
                    HBox box = new HBox(8, dot, new Label(item.getNome()));
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                    setText(null);
                }
            }
        };
    }

    public static HBox criarPreviaRota(OpcaoCor cor) {
        HBox box = new HBox(8);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(6, 10, 6, 10));
        EstiloUi.aplicarFundo(box, "#F8FAFC", 4);
        EstiloUi.aplicarBorda(box, "#CBD5E1", 4, 1);
        atualizarPreviaRota(box, cor);
        return box;
    }

    public static void atualizarPreviaRota(HBox container, OpcaoCor cor) {
        container.getChildren().clear();
        if (cor == null) {
            return;
        }
        Color c = Color.web(cor.getHex());

        Circle origem = new Circle(5, Color.web("#0F4C5C"));
        Line traco1 = new Line(0, 0, 32, 0);
        traco1.setStroke(c);
        traco1.setStrokeWidth(3.5);

        Circle bolaPino = new Circle(9, c);
        Label numPino = new Label("1");
        numPino.setTextFill(Color.WHITE);
        numPino.setFont(Font.font("System", FontWeight.BOLD, 10));
        StackPane pino = new StackPane(bolaPino, numPino);

        Line traco2 = new Line(0, 0, 24, 0);
        traco2.setStroke(c);
        traco2.setStrokeWidth(3.5);

        Label legenda = new Label("Prévia: " + cor.getNome() + " (" + cor.getHex() + ")");
        legenda.setTextFill(Color.web("#334155"));
        legenda.setFont(Font.font("System", 11.5));

        container.getChildren().addAll(origem, traco1, pino, traco2, legenda);
    }
}
