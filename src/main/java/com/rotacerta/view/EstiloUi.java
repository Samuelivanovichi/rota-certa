package com.rotacerta.view;

import com.rotacerta.model.Encomenda;
import com.rotacerta.model.StatusEntrega;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

// Cores, fontes e bordas da interface usando apenas JavaFX (sem CSS)
public class EstiloUi {

    public static final String COR_NAVY = "#1D3557";
    public static final String COR_NAVY_CLARO = "#26466D";
    public static final String COR_PRIMARIA = "#1D4ED8";
    public static final String COR_PRIMARIA_HOVER = "#1E40AF";
    public static final String COR_VERDE = "#15803D";
    public static final String COR_VERDE_HOVER = "#166534";
    public static final String COR_AMBAR = "#B45309";
    public static final String COR_AMBAR_HOVER = "#92400E";
    public static final String COR_FUNDO_JANELA = "#F0F2F5";
    public static final String COR_BORDA = "#CBD5E1";

    private EstiloUi() {
    }

    public static void aplicarFundo(Region regiao, String corHex, double raio) {
        regiao.setBackground(new Background(
                new BackgroundFill(Color.web(corHex), new CornerRadii(raio), Insets.EMPTY)));
    }

    public static void aplicarBorda(Region regiao, String corHex, double raio, double espessura) {
        regiao.setBorder(new Border(new BorderStroke(
                Color.web(corHex), BorderStrokeStyle.SOLID, new CornerRadii(raio), new BorderWidths(espessura))));
    }

    public static void aplicarPainelBranco(Region regiao) {
        aplicarFundo(regiao, "#FFFFFF", 5);
        aplicarBorda(regiao, COR_BORDA, 5, 1);
    }

    public static void aplicarPainelComFaixaLateral(Region regiao, String corFaixaHex) {
        aplicarFundo(regiao, "#FFFFFF", 5);
        regiao.setBorder(new Border(
                new BorderStroke(Color.web(COR_BORDA), BorderStrokeStyle.SOLID, new CornerRadii(5),
                        new BorderWidths(1, 1, 1, 0)),
                new BorderStroke(Color.web(corFaixaHex), BorderStrokeStyle.SOLID, new CornerRadii(5, 0, 0, 5, false),
                        new BorderWidths(0, 0, 0, 4))));
    }

    public static void aplicarPainelAviso(Region regiao) {
        aplicarFundo(regiao, "#FFFBEB", 5);
        aplicarBorda(regiao, "#F59E0B", 5, 1);
    }

    public static void aplicarBotaoPrimario(ButtonBase btn) {
        configurarBotao(btn, COR_NAVY, COR_NAVY_CLARO, "#FFFFFF", null);
    }

    public static void aplicarBotaoVerde(ButtonBase btn) {
        configurarBotao(btn, COR_VERDE, COR_VERDE_HOVER, "#FFFFFF", null);
    }

    public static void aplicarBotaoAmbar(ButtonBase btn) {
        configurarBotao(btn, COR_AMBAR, COR_AMBAR_HOVER, "#FFFFFF", null);
    }

    public static void aplicarBotaoSecundario(ButtonBase btn) {
        configurarBotao(btn, "#E5E7EB", "#D1D5DB", "#1F2937", "#9CA3AF");
    }

    public static void aplicarBotaoPerigo(ButtonBase btn) {
        configurarBotao(btn, "#FEE2E2", "#FECACA", "#991B1B", "#FCA5A5");
    }

    public static void aplicarBotaoMenu(Button btn, boolean ativo) {
        String fundoNormal = ativo ? "#2B507E" : COR_NAVY;
        String fundoHover = ativo ? "#346096" : COR_NAVY_CLARO;
        btn.setFont(Font.font("System", ativo ? FontWeight.BOLD : FontWeight.NORMAL, 13));
        btn.setTextFill(Color.WHITE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(9, 12, 9, 12));
        btn.setCursor(Cursor.HAND);
        aplicarFundo(btn, fundoNormal, 4);

        if (ativo) {
            btn.setBorder(new Border(new BorderStroke(
                    Color.web("#F59E0B"), BorderStrokeStyle.SOLID, CornerRadii.EMPTY,
                    new BorderWidths(0, 0, 0, 3))));
        } else {
            btn.setBorder(Border.EMPTY);
        }

        btn.setOnMouseEntered(e -> aplicarFundo(btn, fundoHover, 4));
        btn.setOnMouseExited(e -> aplicarFundo(btn, fundoNormal, 4));
    }

    private static void configurarBotao(ButtonBase btn, String corNormal, String corHover,
                                        String corTexto, String corBorda) {
        btn.setTextFill(Color.web(corTexto));
        btn.setFont(Font.font("System", FontWeight.BOLD, 12.5));
        btn.setPadding(new Insets(7, 13, 7, 13));
        btn.setCursor(Cursor.HAND);
        aplicarFundo(btn, corNormal, 4);
        if (corBorda != null) {
            aplicarBorda(btn, corBorda, 4, 1);
        } else {
            btn.setBorder(Border.EMPTY);
        }

        btn.setOnMouseEntered(e -> {
            if (!btn.isDisabled()) {
                aplicarFundo(btn, corHover, 4);
            }
        });
        btn.setOnMouseExited(e -> aplicarFundo(btn, corNormal, 4));
    }

    public static Label criarBadge(String texto, String fundoHex, String textoHex) {
        Label lbl = new Label(texto);
        estilizarBadge(lbl, fundoHex, textoHex);
        return lbl;
    }

    public static void estilizarBadge(Label lbl, String fundoHex, String textoHex) {
        lbl.setFont(Font.font("System", FontWeight.BOLD, 11.5));
        lbl.setTextFill(Color.web(textoHex));
        lbl.setPadding(new Insets(3, 8, 3, 8));
        aplicarFundo(lbl, fundoHex, 4);
    }

    public static Label criarBadgeStatus(StatusEntrega status) {
        Label lbl = new Label();
        estilizarBadgeStatus(lbl, status);
        return lbl;
    }

    public static void estilizarBadgeStatus(Label lbl, StatusEntrega status) {
        lbl.setText(status.getDescricao());
        switch (status) {
            case AGUARDANDO_CONFIRMACAO:
                estilizarBadge(lbl, "#FEF3C7", "#92400E");
                break;
            case CONFIRMADA:
                estilizarBadge(lbl, "#DCFCE7", "#166534");
                break;
            case REAGENDADA:
                estilizarBadge(lbl, "#FFEDD5", "#9A3412");
                break;
            case EM_ROTA:
                estilizarBadge(lbl, "#DBEAFE", "#1E40AF");
                break;
            case ENTREGUE:
                estilizarBadge(lbl, "#E2E8F0", "#334155");
                break;
            case TENTATIVA_FRUSTRADA:
                estilizarBadge(lbl, "#FEE2E2", "#991B1B");
                break;
        }
    }

    public static void estilizarPillCodigo(Label lbl) {
        lbl.setFont(Font.font("Monospaced", FontWeight.BOLD, 12.5));
        lbl.setTextFill(Color.web("#1E3A8A"));
        lbl.setPadding(new Insets(4, 10, 4, 10));
        aplicarFundo(lbl, "#EFF6FF", 4);
        aplicarBorda(lbl, "#93C5FD", 4, 1);
    }

    public static void estilizarErroLabel(Label lbl) {
        lbl.setFont(Font.font("System", FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web("#991B1B"));
        lbl.setPadding(new Insets(7, 10, 7, 10));
        aplicarFundo(lbl, "#FEE2E2", 4);
        aplicarBorda(lbl, "#FCA5A5", 4, 1);
    }

    public static void estilizarSucessoLabel(Label lbl) {
        lbl.setFont(Font.font("System", FontWeight.BOLD, 12));
        lbl.setTextFill(Color.web("#166534"));
        lbl.setPadding(new Insets(7, 10, 7, 10));
        aplicarFundo(lbl, "#DCFCE7", 4);
        aplicarBorda(lbl, "#86EFAC", 4, 1);
    }

    public static void estilizarToggleDisponivel(ToggleButton toggle, boolean disponivel) {
        toggle.setSelected(disponivel);
        toggle.setText(disponivel ? "Disponível" : "Indisponível");
        toggle.setFont(Font.font("System", FontWeight.BOLD, 12.5));
        toggle.setPadding(new Insets(7, 14, 7, 14));
        toggle.setCursor(Cursor.HAND);
        if (disponivel) {
            toggle.setTextFill(Color.web("#166534"));
            aplicarFundo(toggle, "#DCFCE7", 4);
            aplicarBorda(toggle, "#16A34A", 4, 1.5);
        } else {
            toggle.setTextFill(Color.web("#991B1B"));
            aplicarFundo(toggle, "#FEE2E2", 4);
            aplicarBorda(toggle, "#DC2626", 4, 1.5);
        }
    }

    public static StackPane criarMarcadorNumerado(int numero, String corHex) {
        Circle circulo = new Circle(12, Color.web(corHex));
        Label texto = new Label(String.valueOf(numero));
        texto.setTextFill(Color.WHITE);
        texto.setFont(Font.font("System", FontWeight.BOLD, 11));
        StackPane stack = new StackPane(circulo, texto);
        stack.setMinSize(24, 24);
        stack.setMaxSize(24, 24);
        return stack;
    }

    public static void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    public static void mostrarHistorico(Encomenda enc) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Histórico da Encomenda");
        alert.setHeaderText("[" + enc.getCodigoEntrega() + "] " + enc.getNome()
                + " — " + enc.getStatus().getDescricao());

        StringBuilder sb = new StringBuilder();
        sb.append("Agendamento atual: ").append(enc.getAgendamentoResumo()).append("\n");
        if (!enc.getObservacaoRecebimento().isBlank()) {
            sb.append("Observação do cliente: ").append(enc.getObservacaoRecebimento()).append("\n");
        }
        sb.append("Viagens desnecessárias evitadas: ").append(enc.getViagensEvitadas())
                .append(" | Tentativas frustradas: ").append(enc.getTentativasFrustradas()).append("\n\n");
        sb.append("Linha do tempo:\n");
        for (String evento : enc.getHistorico()) {
            sb.append("• ").append(evento).append("\n");
        }

        TextArea area = new TextArea(sb.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefWidth(480);
        area.setPrefHeight(220);

        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }
}
