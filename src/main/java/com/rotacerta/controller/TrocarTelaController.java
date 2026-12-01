package com.rotacerta.controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;

import java.io.IOException;
import java.net.URL;

// Faz a navegacao entre as 5 telas principais do sistema
public class TrocarTelaController {
    public static <T> T trocarTela(Node elementoAtual, String caminhoFxml) throws IOException {
        URL url = TrocarTelaController.class.getResource(caminhoFxml);
        if (url == null) {
            throw new IOException("Tela FXML nao encontrada: " + caminhoFxml);
        }
        FXMLLoader loader = new FXMLLoader(url);
        Parent novaTela = loader.load();

        Scene scene = elementoAtual.getScene();
        if (scene != null) {
            scene.setRoot(novaTela);
        }
        return loader.getController();
    }
}
