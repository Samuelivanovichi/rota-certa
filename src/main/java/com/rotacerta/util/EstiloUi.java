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

// Utilitario de aparencia feito 100% com classes JavaFX puras (sem CSS)
public class EstiloUi {
    public static final Color FUNDO_GERAL = Color.web("#F1F5F9");
    public static final Color FUNDO_CARTAO = Color.WHITE;
    public static final Color FUNDO_TOPO = Color.web("#0F172A");
    public static final Color FUNDO_DESTAQUE = Color.web("#EFF6FF");
    public static final Color FUNDO_AVISO = Color.web("#FEF3C7");
    public static final Color BORDA_SUAVE = Color.web("#CBD5E1");
    public static final Color BORDA_AZUL = Color.web("#93C5FD");
    public static final Color AZUL_PRIMARIO = Color.web("#1D4ED8");
    public static final Color VERDE_SUCESSO = Color.web("#15803D");
    public static final Color LARANJA_ALERTA = Color.web("#C2410C");
    public static final Color VERMELHO_ERRO = Color.web("#B91C1C");
    public static final Color CINZA_BOTAO = Color.web("#475569");
    public static final Color TEXTO_ESCURO = Color.web("#0F172A");
    public static final Color TEXTO_SUAVE = Color.web("#475569");

    public static void aplicarFundo(Region regiao, Color cor, double raio) {
        regiao.setBackground(new Background(new BackgroundFill(cor, new CornerRadii(raio), Insets.EMPTY)));
    }

    public static void aplicarCartao(Region regiao) {
        aplicarFundo(regiao, FUNDO_CARTAO, 10);
        regiao.setBorder(new Border(new BorderStroke(
                BORDA_SUAVE, BorderStrokeStyle.SOLID, new CornerRadii(10), new BorderWidths(1))));
    }

    public static void aplicarCartaoDestaque(Region regiao, Color fundo, Color borda) {
        aplicarFundo(regiao, fundo, 8);
        regiao.setBorder(new Border(new BorderStroke(
                borda, BorderStrokeStyle.SOLID, new CornerRadii(8), new BorderWidths(1.2))));
    }

    public static void estilizarBotao(Button botao, Color corFundo, Color corTexto) {
        aplicarFundo(botao, corFundo, 6);
        botao.setTextFill(corTexto);
        botao.setFont(Font.font("System", FontWeight.BOLD, 12));
        botao.setPadding(new Insets(7, 13, 7, 13));
    }

    public static void estilizarBotaoContorno(Button botao, Color corBorda, Color corTexto) {
        aplicarFundo(botao, Color.WHITE, 6);
        botao.setBorder(new Border(new BorderStroke(
                corBorda, BorderStrokeStyle.SOLID, new CornerRadii(6), new BorderWidths(1.2))));
        botao.setTextFill(corTexto);
        botao.setFont(Font.font("System", FontWeight.BOLD, 12));
        botao.setPadding(new Insets(6, 12, 6, 12));
    }

    public static void estilizarBadgeStatus(Label label, StatusPedido status) {
        if (label == null || status == null) {
            return;
        }
        Color fundo = Color.web("#E2E8F0");
        Color texto = Color.web("#334155");

        if (status == StatusPedido.AGUARDANDO_CONFIRMACAO) {
            fundo = Color.web("#FEF3C7");
            texto = Color.web("#92400E");
        } else if (status == StatusPedido.CONFIRMADO) {
            fundo = Color.web("#DCFCE7");
            texto = Color.web("#166534");
        } else if (status == StatusPedido.PENDENTE) {
            fundo = Color.web("#E0E7FF");
            texto = Color.web("#3730A3");
        } else if (status == StatusPedido.INDISPONIVEL) {
            fundo = Color.web("#FFEDD5");
            texto = Color.web("#9A3412");
        } else if (status == StatusPedido.REAGENDAMENTO_SOLICITADO) {
            fundo = Color.web("#F3E8FF");
            texto = Color.web("#6B21A8");
        } else if (status == StatusPedido.REAGENDADO) {
            fundo = Color.web("#DBEAFE");
            texto = Color.web("#1E40AF");
        } else if (status == StatusPedido.EM_ROTA) {
            fundo = Color.web("#CFFAFE");
            texto = Color.web("#155E75");
        } else if (status == StatusPedido.ENTREGUE) {
            fundo = Color.web("#BBF7D0");
            texto = Color.web("#14532D");
        } else if (status == StatusPedido.NAO_REALIZADO) {
            fundo = Color.web("#FEE2E2");
            texto = Color.web("#991B1B");
        }

        label.setText(status.getDescricao());
        label.setTextFill(texto);
        label.setFont(Font.font("System", FontWeight.BOLD, 11));
        label.setPadding(new Insets(3, 9, 3, 9));
        aplicarFundo(label, fundo, 12);
    }

    public static void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }

    public static void mostrarHistoricoPedido(Pedido pedido) {
        if (pedido == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Pedido: ").append(pedido.getId()).append(" - ").append(pedido.getDescricao()).append("\n");
        sb.append("Código de confirmação: ").append(pedido.getCodigoConfirmacao()).append("\n");
        sb.append("Status atual: ").append(pedido.getStatus().getDescricao()).append("\n");
        if (!pedido.getRecebidoPor().isBlank()) {
            sb.append("Recebido por: ").append(pedido.getRecebidoPor()).append("\n");
        }
        sb.append("\nHistórico de eventos e tentativas:\n");
        for (String evento : pedido.getHistorico()) {
            sb.append("• ").append(evento).append("\n");
        }

        TextArea area = new TextArea(sb.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefWidth(520);
        area.setPrefHeight(300);

        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle("Histórico do Pedido " + pedido.getId());
        alerta.setHeaderText(pedido.getDescricao());
        alerta.getDialogPane().setContent(area);
        alerta.showAndWait();
    }
}
