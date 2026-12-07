package com.rotacerta.util;

import com.rotacerta.model.Pedido;
import com.rotacerta.model.StatusPedido;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

// Estilizacao enxuta 100% em JavaFX puro (sem CSS) e alertas do sistema
public class EstiloUi {
    public static final Color FUNDO = Color.web("#F1F5F9");
    public static final Color TOPO = Color.web("#0F172A");
    public static final Color AZUL = Color.web("#1D4ED8");
    public static final Color VERDE = Color.web("#15803D");
    public static final Color LARANJA = Color.web("#C2410C");
    public static final Color VERMELHO = Color.web("#B91C1C");
    public static final Color CINZA = Color.web("#475569");

    public static void fundo(Region r, Color cor, double raio) {
        r.setBackground(new Background(new BackgroundFill(cor, new CornerRadii(raio), Insets.EMPTY)));
    }

    public static void cartao(Region r) {
        cartao(r, Color.WHITE, Color.web("#CBD5E1"));
    }

    public static void cartao(Region r, Color bg, Color borda) {
        fundo(r, bg, 8);
        r.setBorder(new Border(new BorderStroke(borda, BorderStrokeStyle.SOLID, new CornerRadii(8), new BorderWidths(1))));
    }

    public static void botao(Button b, Color cor) {
        fundo(b, cor, 6);
        b.setTextFill(Color.WHITE);
        b.setFont(Font.font("System", FontWeight.BOLD, 12));
    }

    public static void badgeStatus(Label lbl, StatusPedido st) {
        if (lbl == null || st == null) return;
        Color bg = Color.web("#E2E8F0"), txt = Color.web("#334155");
        if (st == StatusPedido.AGUARDANDO_CONFIRMACAO) { bg = Color.web("#FEF3C7"); txt = Color.web("#92400E"); }
        else if (st == StatusPedido.CONFIRMADO || st == StatusPedido.ENTREGUE) { bg = Color.web("#DCFCE7"); txt = Color.web("#166534"); }
        else if (st == StatusPedido.PENDENTE || st == StatusPedido.REAGENDADO) { bg = Color.web("#DBEAFE"); txt = Color.web("#1E40AF"); }
        else if (st == StatusPedido.INDISPONIVEL) { bg = Color.web("#FFEDD5"); txt = Color.web("#9A3412"); }
        else if (st == StatusPedido.REAGENDAMENTO_SOLICITADO) { bg = Color.web("#F3E8FF"); txt = Color.web("#6B21A8"); }
        else if (st == StatusPedido.EM_ROTA) { bg = Color.web("#CFFAFE"); txt = Color.web("#155E75"); }
        else if (st == StatusPedido.NAO_REALIZADO) { bg = Color.web("#FEE2E2"); txt = Color.web("#991B1B"); }

        lbl.setText(st.getDescricao());
        lbl.setTextFill(txt);
        lbl.setFont(Font.font("System", FontWeight.BOLD, 11));
        lbl.setPadding(new Insets(3, 8, 3, 8));
        fundo(lbl, Color.TRANSPARENT, 10);
    }

    public static void alerta(Alert.AlertType tipo, String titulo, String msg) {
        Alert a = new Alert(tipo);
        a.setTitle(titulo);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    public static void mostrarHistorico(Pedido p) {
        if (p == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(p.getId()).append(" - ").append(p.getDescricao())
          .append("\nCódigo: ").append(p.getCodigoConfirmacao())
          .append(" | Status: ").append(p.getStatus().getDescricao()).append("\n\n");
        for (String ev : p.getHistorico()) sb.append("• ").append(ev).append("\n");
        TextArea area = new TextArea(sb.toString());
        area.setEditable(false);
        area.setWrapText(true);
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Histórico do Pedido " + p.getId());
        a.setHeaderText(p.getDescricao());
        a.getDialogPane().setContent(area);
        a.showAndWait();
    }
}
