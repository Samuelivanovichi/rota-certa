package com.rotacerta.util;

import javafx.scene.control.TextField;

// Mascaras simples de CPF, CNPJ e telefone para os campos de cadastro
public class MaskUtil {
    public static void limitarTamanho(TextField campo, int max) {
        campo.textProperty().addListener((obs, antigo, novo) -> {
            if (novo != null && novo.length() > max) {
                campo.setText(antigo);
            }
        });
    }

    public static String limparEspacos(String texto) {
        return texto == null ? "" : texto.trim();
    }

    public static boolean emailValido(String email) {
        if (email == null) return false;
        String limpo = email.trim();
        int arroba = limpo.indexOf('@');
        return arroba > 0 && limpo.indexOf('.', arroba) > arroba + 1;
    }
}
