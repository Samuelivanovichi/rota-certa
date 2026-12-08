package com.rotacerta.view;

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

public class EstiloUi {
    public static final Color FUNDO = Color.web("#F1F5F9");
    public static final Color TOPO = Color.web("#0F172A");
    public static final Color AZUL = Color.web("#1D4ED8");
    public static final Color VERDE = Color.web("#15803D");
    public static final Color LARANJA = Color.web("#C2410C");
    public static final Color VERMELHO = Color.web("#B91C1C");
    public static final Color CINZA = Color.web("#475569");

    public static void fundo(Region painel, Color cor, double raio) {
        painel.setBackground(new Background(new BackgroundFill(cor, new CornerRadii(raio), Insets.EMPTY)));
    }

    public static void cartao(Region painel) {
        cartao(painel, Color.WHITE, Color.web("#CBD5E1"));
    }

    public static void cartao(Region painel, Color corFundo, Color corBorda) {
        fundo(painel, corFundo, 8);
        painel.setBorder(new Border(new BorderStroke(corBorda, BorderStrokeStyle.SOLID, new CornerRadii(8), new BorderWidths(1))));
    }

    public static void botao(Button botao, Color cor) {
        fundo(botao, cor, 6);
        botao.setTextFill(Color.WHITE);
        botao.setFont(new Font("Segoe UI Semibold", 14));
    }

    public static void badgeStatus(Label label, StatusPedido status) {
        if (label == null || status == null) return;
        Color corTexto = Color.web("#334155");
        if (status == StatusPedido.AGUARDANDO_CONFIRMACAO) corTexto = Color.web("#92400E");
        else if (status == StatusPedido.CONFIRMADO || status == StatusPedido.ENTREGUE) corTexto = Color.web("#166534");
        else if (status == StatusPedido.PENDENTE || status == StatusPedido.REAGENDADO) corTexto = Color.web("#1E40AF");
        else if (status == StatusPedido.INDISPONIVEL) corTexto = Color.web("#9A3412");
        else if (status == StatusPedido.REAGENDAMENTO_SOLICITADO) corTexto = Color.web("#6B21A8");
        else if (status == StatusPedido.EM_ROTA) corTexto = Color.web("#155E75");
        else if (status == StatusPedido.NAO_REALIZADO) corTexto = Color.web("#991B1B");

        label.setText(status.getDescricao());
        label.setTextFill(corTexto);
        label.setFont(new Font("Segoe UI Semibold", 11));
        label.setPadding(new Insets(3, 8, 3, 8));
        fundo(label, Color.TRANSPARENT, 10);
    }

    public static void alerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }

    public static void mostrarHistorico(Pedido pedido, boolean mostrarCodigo) {
        if (pedido == null) return;
        StringBuilder texto = new StringBuilder();
        texto.append(pedido.getId()).append(" - ").append(pedido.getDescricao()).append("\n");
        if (mostrarCodigo) {
            texto.append("Código: ").append(pedido.getCodigoConfirmacao()).append(" | ");
        }
        texto.append("Status: ").append(pedido.getStatus().getDescricao()).append("\n\n");
        for (String evento : pedido.getHistorico()) {
            texto.append("• ").append(evento).append("\n");
        }

        TextArea areaTexto = new TextArea(texto.toString());
        areaTexto.setEditable(false);
        areaTexto.setWrapText(true);
        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Histórico do Pedido " + pedido.getId());
        alerta.setHeaderText(pedido.getDescricao());
        alerta.getDialogPane().setContent(areaTexto);
        alerta.showAndWait();
    }
}
