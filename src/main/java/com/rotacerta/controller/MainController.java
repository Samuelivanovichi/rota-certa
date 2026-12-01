package com.rotacerta.controller;

import com.rotacerta.App;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.Usuario;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.BorderStrokeStyle;
import javafx.scene.layout.BorderWidths;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Controller da janela principal ({@code main_layout.fxml}) com menu lateral,
 * troca rápida de usuário e barra de status inferior.
 */
public class MainController {

    public enum TipoToast {
        SUCESSO, INFO, ERRO
    }

    private static MainController instanciaAtiva;

    @FXML private BorderPane rootBorderPane;
    @FXML private VBox boxSidebar;
    @FXML private ComboBox<Usuario> cmbTrocaRapida;
    @FXML private VBox boxCardUsuario;
    @FXML private Label lblPerfilAtivo;
    @FXML private Label lblUsuarioAtivo;
    @FXML private Label lblResumoUsuario;
    @FXML private VBox boxMenuNavegacao;
    @FXML private Button btnVoltarLogin;
    @FXML private StackPane painelConteudo;
    @FXML private HBox boxBarraStatus;
    @FXML private Label lblStatusBarra;

    private final SessaoService sessaoService = SessaoService.getInstance();
    private final List<Button> botoesNavegacao = new ArrayList<>();
    private final List<String> caminhosMenu = new ArrayList<>();
    private Button botaoAtivo;
    private boolean atualizandoSessaoProgramaticamente;

    @FXML
    public void initialize() {
        instanciaAtiva = this;
        aplicarEstilosEstrutura();
        configurarComboTrocaRapida();
        atualizarSidebarECarregarTelaInicial();
    }

    private void aplicarEstilosEstrutura() {
        EstiloUi.aplicarFundo(boxSidebar, EstiloUi.COR_NAVY, 0);
        EstiloUi.aplicarFundo(painelConteudo, EstiloUi.COR_FUNDO_JANELA, 0);

        EstiloUi.aplicarFundo(boxCardUsuario, "#162A45", 4);
        EstiloUi.aplicarBorda(boxCardUsuario, "#334E68", 4, 1);

        EstiloUi.estilizarBadge(lblPerfilAtivo, "#D97706", "#FFFFFF");

        EstiloUi.aplicarFundo(btnVoltarLogin, "#334E68", 4);
        btnVoltarLogin.setTextFill(Color.WHITE);

        EstiloUi.aplicarFundo(boxBarraStatus, "#E5E7EB", 0);
        boxBarraStatus.setBorder(new Border(new BorderStroke(
                Color.web("#CBD5E1"), BorderStrokeStyle.SOLID, CornerRadii.EMPTY,
                new BorderWidths(1, 0, 0, 0))));
    }

    private void configurarComboTrocaRapida() {
        cmbTrocaRapida.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Usuario item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText("[" + item.getPerfil().getDescricao() + "] " + item.getNome());
                }
            }
        });
        cmbTrocaRapida.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Usuario item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText("[" + item.getPerfil().getDescricao() + "] " + item.getNome());
                }
            }
        });

        cmbTrocaRapida.valueProperty().addListener((obs, antigo, novo) -> {
            if (atualizandoSessaoProgramaticamente || novo == null) {
                return;
            }
            if (!novo.equals(sessaoService.getUsuarioLogado())) {
                sessaoService.setUsuarioLogado(novo);
                atualizarSidebarECarregarTelaInicial();
                atualizarStatus("Sessão alternada para: " + novo.getNome()
                        + " (" + novo.getPerfil().getDescricao() + ").", TipoToast.INFO);
            }
        });
    }

    public void atualizarSidebarECarregarTelaInicial() {
        Usuario ativo = sessaoService.getUsuarioLogado();
        if (ativo == null) {
            App.mostrarLoginCadastro();
            return;
        }

        atualizandoSessaoProgramaticamente = true;
        try {
            cmbTrocaRapida.getItems().setAll(sessaoService.getUsuarioService().listarTodosUsuarios());
            cmbTrocaRapida.setValue(ativo);
        } finally {
            atualizandoSessaoProgramaticamente = false;
        }

        atualizarResumoUsuarioSidebar();
        construirMenuDinamico(ativo.getPerfil());
    }

    public void atualizarResumoUsuarioSidebar() {
        Usuario ativo = sessaoService.getUsuarioLogado();
        if (ativo == null) {
            return;
        }
        lblPerfilAtivo.setText(ativo.getPerfil().getDescricao());
        lblUsuarioAtivo.setText(ativo.getNome());
        lblResumoUsuario.setText(ativo.getResumoContextual());
    }

    private void construirMenuDinamico(PerfilUsuario perfil) {
        boxMenuNavegacao.getChildren().clear();
        botoesNavegacao.clear();
        caminhosMenu.clear();

        if (perfil == PerfilUsuario.EMPRESA) {
            Button btnPedidos = adicionarItemMenu("Meus Pedidos", "/com/rotacerta/fxml/cadastro_view.fxml");
            adicionarItemMenu("Frota de Entregadores", "/com/rotacerta/fxml/frota_view.fxml");
            adicionarItemMenu("Central de Rotas", "/com/rotacerta/fxml/mapa_rota_view.fxml");
            selecionarMenu(btnPedidos, "/com/rotacerta/fxml/cadastro_view.fxml");
        } else if (perfil == PerfilUsuario.CLIENTE) {
            Button btnCliente = adicionarItemMenu("Minhas Encomendas", "/com/rotacerta/fxml/confirmacao_view.fxml");
            selecionarMenu(btnCliente, "/com/rotacerta/fxml/confirmacao_view.fxml");
        } else {
            Button btnRota = adicionarItemMenu("Minha Rota", "/com/rotacerta/fxml/entregador_view.fxml");
            selecionarMenu(btnRota, "/com/rotacerta/fxml/entregador_view.fxml");
        }
    }

    private Button adicionarItemMenu(String titulo, String fxmlPath) {
        Button botao = new Button(titulo);
        botao.setMaxWidth(Double.MAX_VALUE);
        EstiloUi.aplicarBotaoMenu(botao, false);
        botao.setOnAction(e -> selecionarMenu(botao, fxmlPath));
        boxMenuNavegacao.getChildren().add(botao);
        botoesNavegacao.add(botao);
        caminhosMenu.add(fxmlPath);
        return botao;
    }

    private void selecionarMenu(Button botaoSelecionado, String fxmlPath) {
        this.botaoAtivo = botaoSelecionado;
        for (Button b : botoesNavegacao) {
            EstiloUi.aplicarBotaoMenu(b, b == botaoAtivo);
        }
        carregarSubTela(fxmlPath);
    }

    private void carregarSubTela(String fxmlPath) {
        try {
            URL url = Objects.requireNonNull(
                    getClass().getResource(fxmlPath),
                    "Subtela FXML não encontrada: " + fxmlPath);
            Parent view = FXMLLoader.load(url);
            painelConteudo.getChildren().setAll(view);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao carregar subtela: " + fxmlPath, e);
        }
    }

    @FXML
    private void onSair() {
        instanciaAtiva = null;
        App.mostrarLoginCadastro();
    }

    public static void notificar(String mensagem, TipoToast tipo) {
        if (instanciaAtiva != null) {
            instanciaAtiva.atualizarStatus(mensagem, tipo);
        }
    }

    public static void atualizarCardSessao() {
        if (instanciaAtiva != null) {
            instanciaAtiva.atualizarResumoUsuarioSidebar();
        }
    }

    public void atualizarStatus(String mensagem, TipoToast tipo) {
        if (lblStatusBarra == null) {
            return;
        }
        lblStatusBarra.setText(mensagem);
        if (tipo == TipoToast.ERRO) {
            lblStatusBarra.setTextFill(Color.web("#991B1B"));
        } else if (tipo == TipoToast.SUCESSO) {
            lblStatusBarra.setTextFill(Color.web("#166534"));
        } else {
            lblStatusBarra.setTextFill(Color.web("#1E3A8A"));
        }
    }
}
