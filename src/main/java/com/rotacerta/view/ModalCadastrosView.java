package com.rotacerta.view;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.service.SessaoSistema;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ModalCadastrosView {

    public static void abrir(SessaoSistema sessao, Runnable aoAtualizar) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Clientes e Entregadores");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TabPane abas = new TabPane();
        abas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        abas.setPrefSize(520, 340);

        ListView<Cliente> listaClientes = new ListView<>();
        listaClientes.getItems().setAll(sessao.getControleUsuario().listarClientes());
        TextField nomeCliente = new TextField();
        TextField docCliente = new TextField();
        TextField emailCliente = new TextField();
        TextField enderecoCliente = new TextField();
        nomeCliente.setPromptText("Nome");
        docCliente.setPromptText("CPF");
        emailCliente.setPromptText("E-mail (senha: 123)");
        enderecoCliente.setPromptText("Endereço");
        Button btnAddCliente = new Button("Adicionar Cliente");
        btnAddCliente.setOnAction(evento -> {
            try {
                sessao.getControleUsuario().cadastrarUsuario(
                        PerfilUsuario.USUARIO, nomeCliente.getText(), docCliente.getText(), "",
                        emailCliente.getText(), "123", enderecoCliente.getText());
                nomeCliente.clear();
                docCliente.clear();
                emailCliente.clear();
                enderecoCliente.clear();
                listaClientes.getItems().setAll(sessao.getControleUsuario().listarClientes());
                if (aoAtualizar != null) aoAtualizar.run();
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Cliente", erro.getMessage());
            }
        });
        abas.getTabs().add(new Tab("Clientes",
                new VBox(6, listaClientes, new HBox(6, nomeCliente, docCliente), emailCliente, enderecoCliente, btnAddCliente)));

        ListView<Entregador> listaEntregadores = new ListView<>();
        listaEntregadores.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
        TextField nomeEntregador = new TextField();
        TextField docEntregador = new TextField();
        TextField emailEntregador = new TextField();
        TextField veiculoEntregador = new TextField();
        TextField limiteEntregador = new TextField("3");
        nomeEntregador.setPromptText("Nome");
        docEntregador.setPromptText("CPF");
        emailEntregador.setPromptText("E-mail (senha: 123)");
        veiculoEntregador.setPromptText("Veículo");
        limiteEntregador.setPromptText("Limite de entregas");
        Button btnAddEntregador = new Button("Adicionar Entregador");
        btnAddEntregador.setOnAction(evento -> {
            try {
                int limite = Integer.parseInt(limiteEntregador.getText().trim());
                if (limite <= 0) {
                    throw new IllegalArgumentException("O limite de entregas deve ser maior que zero.");
                }
                Entregador novo = (Entregador) sessao.getControleUsuario().cadastrarUsuario(
                        PerfilUsuario.ENTREGADOR, nomeEntregador.getText(), docEntregador.getText(), "",
                        emailEntregador.getText(), "123", veiculoEntregador.getText());
                novo.setLimiteEntregas(limite);
                sessao.getControleUsuario().salvar();

                nomeEntregador.clear();
                docEntregador.clear();
                emailEntregador.clear();
                veiculoEntregador.clear();
                limiteEntregador.setText("3");
                listaEntregadores.getItems().setAll(sessao.getControleUsuario().listarEntregadores());
                if (aoAtualizar != null) aoAtualizar.run();
            } catch (NumberFormatException erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Entregador", "Informe um número inteiro válido para o limite de entregas.");
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Entregador", erro.getMessage());
            }
        });
        abas.getTabs().add(new Tab("Entregadores", new VBox(6, listaEntregadores,
                new HBox(6, nomeEntregador, docEntregador), emailEntregador,
                new HBox(6, veiculoEntregador, limiteEntregador), btnAddEntregador)));

        dialog.getDialogPane().setContent(abas);
        dialog.showAndWait();
    }
}