package com.rotacerta.view;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.service.SessaoSistema;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ModalCadastrosView {

    public static void abrir(SessaoSistema sessao, Empresa empresa, Runnable aoAtualizar) {
        if (empresa == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Clientes e Entregadores - " + empresa.getNome() + " (" + empresa.getId() + ")");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TabPane abas = new TabPane();
        abas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        abas.setPrefSize(540, 420);

        ListView<Cliente> listaClientes = new ListView<>();
        listaClientes.getItems().setAll(sessao.getControleUsuario().listarClientesDaEmpresa(empresa.getId()));

        TextField codigoCliente = new TextField();
        codigoCliente.setPromptText("Código do cliente (ex: CLI-5)");
        HBox.setHgrow(codigoCliente, Priority.ALWAYS);
        Button btnVincularCliente = new Button("Adicionar por Código");
        btnVincularCliente.setOnAction(evento -> {
            try {
                Cliente vinculado = sessao.getControleUsuario().vincularClientePorCodigo(
                        empresa.getId(), codigoCliente.getText());
                codigoCliente.clear();
                listaClientes.getItems().setAll(sessao.getControleUsuario().listarClientesDaEmpresa(empresa.getId()));
                if (aoAtualizar != null) aoAtualizar.run();
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Cliente Adicionado",
                        vinculado.getNome() + " (" + vinculado.getId() + ") foi adicionado à empresa.");
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Cliente", erro.getMessage());
            }
        });

        TextField nomeCliente = new TextField();
        TextField docCliente = new TextField();
        TextField emailCliente = new TextField();
        TextField enderecoCliente = new TextField();
        nomeCliente.setPromptText("Nome");
        docCliente.setPromptText("CPF");
        emailCliente.setPromptText("E-mail (senha: 123)");
        enderecoCliente.setPromptText("Endereço");
        HBox.setHgrow(nomeCliente, Priority.ALWAYS);
        HBox.setHgrow(docCliente, Priority.ALWAYS);
        Button btnAddCliente = new Button("Cadastrar Novo Cliente");
        btnAddCliente.setOnAction(evento -> {
            try {
                Cliente novo = (Cliente) sessao.getControleUsuario().cadastrarUsuario(
                        PerfilUsuario.USUARIO, nomeCliente.getText(), docCliente.getText(), "",
                        emailCliente.getText(), "123", enderecoCliente.getText());
                sessao.getControleUsuario().vincularClientePorCodigo(empresa.getId(), novo.getId());
                nomeCliente.clear();
                docCliente.clear();
                emailCliente.clear();
                enderecoCliente.clear();
                listaClientes.getItems().setAll(sessao.getControleUsuario().listarClientesDaEmpresa(empresa.getId()));
                if (aoAtualizar != null) aoAtualizar.run();
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Cliente Cadastrado",
                        "Cliente cadastrado com código: " + novo.getId());
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Cliente", erro.getMessage());
            }
        });
        VBox abaClientes = new VBox(6,
                listaClientes,
                new Label("Adicionar cliente já existente por código:"),
                new HBox(6, codigoCliente, btnVincularCliente),
                new Separator(),
                new Label("Ou cadastrar novo cliente nesta empresa:"),
                new HBox(6, nomeCliente, docCliente),
                emailCliente,
                enderecoCliente,
                btnAddCliente);
        abaClientes.setPadding(new Insets(8));
        abas.getTabs().add(new Tab("Clientes", abaClientes));

        ListView<Entregador> listaEntregadores = new ListView<>();
        listaEntregadores.getItems().setAll(sessao.getControleUsuario().listarEntregadoresDaEmpresa(empresa.getId()));

        TextField codigoEntregador = new TextField();
        codigoEntregador.setPromptText("Código do entregador (ex: ENT-4)");
        HBox.setHgrow(codigoEntregador, Priority.ALWAYS);
        Button btnVincularEntregador = new Button("Adicionar por Código");
        btnVincularEntregador.setOnAction(evento -> {
            try {
                Entregador vinculado = sessao.getControleUsuario().vincularEntregadorPorCodigo(
                        empresa.getId(), codigoEntregador.getText());
                codigoEntregador.clear();
                listaEntregadores.getItems().setAll(sessao.getControleUsuario().listarEntregadoresDaEmpresa(empresa.getId()));
                if (aoAtualizar != null) aoAtualizar.run();
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Entregador Adicionado",
                        vinculado.getNome() + " (" + vinculado.getId() + ") foi adicionado à empresa.");
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Entregador", erro.getMessage());
            }
        });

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
        HBox.setHgrow(nomeEntregador, Priority.ALWAYS);
        HBox.setHgrow(docEntregador, Priority.ALWAYS);
        HBox.setHgrow(veiculoEntregador, Priority.ALWAYS);
        Button btnAddEntregador = new Button("Cadastrar Novo Entregador");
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
                sessao.getControleUsuario().vincularEntregadorPorCodigo(empresa.getId(), novo.getId());

                nomeEntregador.clear();
                docEntregador.clear();
                emailEntregador.clear();
                veiculoEntregador.clear();
                limiteEntregador.setText("3");
                listaEntregadores.getItems().setAll(sessao.getControleUsuario().listarEntregadoresDaEmpresa(empresa.getId()));
                if (aoAtualizar != null) aoAtualizar.run();
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Entregador Cadastrado",
                        "Entregador cadastrado com código: " + novo.getId());
            } catch (NumberFormatException erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Entregador", "Informe um número inteiro válido para o limite de entregas.");
            } catch (Exception erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Entregador", erro.getMessage());
            }
        });
        VBox abaEntregadores = new VBox(6,
                listaEntregadores,
                new Label("Adicionar entregador já existente por código:"),
                new HBox(6, codigoEntregador, btnVincularEntregador),
                new Separator(),
                new Label("Ou cadastrar novo entregador nesta empresa:"),
                new HBox(6, nomeEntregador, docEntregador),
                emailEntregador,
                new HBox(6, veiculoEntregador, limiteEntregador),
                btnAddEntregador);
        abaEntregadores.setPadding(new Insets(8));
        abas.getTabs().add(new Tab("Entregadores", abaEntregadores));

        dialog.getDialogPane().setContent(abas);
        dialog.showAndWait();
    }
}
