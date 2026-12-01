package com.rotacerta;

import com.rotacerta.controller.SessaoSistema;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class RotaCertaApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        // Garante que os dados iniciais existam ao abrir o sistema
        SessaoSistema.getInstance();

        FXMLLoader fxmlLoader = new FXMLLoader(RotaCertaApplication.class.getResource("/com/rotacerta/TelaLoginCadastro.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1180, 740);
        stage.setTitle("Rota Certa - Sistema de Gerenciamento e Confirmação de Entregas");
        stage.setMinWidth(1020);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
