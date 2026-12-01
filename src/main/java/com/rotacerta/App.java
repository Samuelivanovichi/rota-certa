package com.rotacerta;

import com.rotacerta.service.SessaoService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

/**
 * Ponto de entrada do sistema Rota Certa (Java 21 + JavaFX 21).
 * Carrega os dados salvos localmente em CSV e abre a janela principal.
 */
public class App extends Application {

    private static Stage primaryStage;
    private static final double LARGURA_PADRAO = 1280;
    private static final double ALTURA_PADRAO = 800;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        SessaoService.getInstance();

        stage.setTitle("Rota Certa - Logística e Entregas | Vitória da Conquista - BA");
        stage.setMinWidth(1040);
        stage.setMinHeight(700);
        stage.setWidth(LARGURA_PADRAO);
        stage.setHeight(ALTURA_PADRAO);

        mostrarLoginCadastro();
        stage.show();
    }

    public static void mostrarLoginCadastro() {
        SessaoService.getInstance().encerrarSessao();
        carregarCena("/com/rotacerta/fxml/login_cadastro_view.fxml");
    }

    public static void mostrarPainelPrincipal() {
        carregarCena("/com/rotacerta/fxml/main_layout.fxml");
    }

    private static void carregarCena(String fxmlPath) {
        try {
            URL fxmlUrl = Objects.requireNonNull(
                    App.class.getResource(fxmlPath),
                    "Arquivo FXML não encontrado: " + fxmlPath);
            Parent root = FXMLLoader.load(fxmlUrl);

            Scene scene = primaryStage.getScene();
            if (scene == null) {
                scene = new Scene(root, LARGURA_PADRAO, ALTURA_PADRAO);
                primaryStage.setScene(scene);
            } else {
                scene.setRoot(root);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao carregar tela: " + fxmlPath, e);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
