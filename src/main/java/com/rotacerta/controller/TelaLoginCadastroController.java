package com.rotacerta.controller;

import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.Usuario;
import com.rotacerta.util.EstiloUi;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.Optional;

// Tela 01 (Compartilhada): Login, recuperacao de senha e cadastro
public class TelaLoginCadastroController {
    @FXML private BorderPane raizPane;
    @FXML private VBox painelLateral;
    @FXML private Label lblMarca, lblSubtitulo, lblNomeCad, lblExtraCad;
    @FXML private TextField txtEmailLogin, txtNomeCad, txtDocCad, txtTelCad, txtEmailCad, txtExtraCad;
    @FXML private PasswordField txtSenhaLogin, txtSenhaCad;
    @FXML private ComboBox<PerfilUsuario> cbPerfilCadastro;
    @FXML private Button btnEntrar, btnRecuperar, btnDemoCli, btnDemoEmp, btnDemoEnt, btnRestaurar, btnCadastrar;

    private SessaoSistema sessao;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();

        cbPerfilCadastro.getItems().addAll(PerfilUsuario.USUARIO, PerfilUsuario.EMPRESA, PerfilUsuario.ENTREGADOR);
        cbPerfilCadastro.getSelectionModel().select(PerfilUsuario.USUARIO);
        cbPerfilCadastro.valueProperty().addListener((o, a, novo) -> atualizarLabels(novo));
    }

    private void atualizarLabels(PerfilUsuario p) {
        if (p == PerfilUsuario.EMPRESA) {
            lblNomeCad.setText("Razão Social / Nome da Empresa");
            lblExtraCad.setText("Endereço da empresa");
        } else if (p == PerfilUsuario.ENTREGADOR) {
            lblNomeCad.setText("Nome completo do entregador");
            lblExtraCad.setText("Veículo (ex: Moto CG 160)");
        } else {
            lblNomeCad.setText("Nome completo");
            lblExtraCad.setText("Endereço de entrega");
        }
    }

    @FXML
    private void handleEntrar() {
        try {
            Usuario u = sessao.getControleUsuario().login(txtEmailLogin.getText(), txtSenhaLogin.getText());
            abrirTelaPerfil(u);
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro ao entrar", e.getMessage());
        }
    }

    @FXML
    private void handleRecuperarSenha() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Recuperar Senha");
        dialog.setHeaderText("Confirme seu e-mail e CPF/CNPJ para definir uma nova senha");
        ButtonType salvar = new ButtonType("Redefinir", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(salvar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));
        TextField email = new TextField(txtEmailLogin.getText());
        TextField doc = new TextField();
        PasswordField nova = new PasswordField();
        grid.add(new Label("E-mail:"), 0, 0); grid.add(email, 1, 0);
        grid.add(new Label("CPF / CNPJ:"), 0, 1); grid.add(doc, 1, 1);
        grid.add(new Label("Nova senha:"), 0, 2); grid.add(nova, 1, 2);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == salvar) {
            try {
                sessao.getControleUsuario().recuperarSenha(email.getText(), doc.getText(), nova.getText());
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Recuperar Senha", "Senha atualizada! Agora você já pode entrar.");
            } catch (Exception e) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Recuperar Senha", e.getMessage());
            }
        }
    }

    @FXML
    private void handleCadastrar() {
        try {
            Usuario u = sessao.getControleUsuario().cadastrarUsuario(
                    cbPerfilCadastro.getValue(), txtNomeCad.getText(), txtDocCad.getText(),
                    txtTelCad.getText(), txtEmailCad.getText(), txtSenhaCad.getText(), txtExtraCad.getText());
            abrirTelaPerfil(u);
        } catch (Exception e) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro no cadastro", e.getMessage());
        }
    }

    @FXML private void handleDemoUsuario() { entrarDemo("ana@email.com"); }
    @FXML private void handleDemoEmpresa() { entrarDemo("vitoria@rotacerta.com"); }
    @FXML private void handleDemoEntregador() { entrarDemo("lucas@rotacerta.com"); }

    @FXML
    private void handleRestaurarDemo() {
        sessao.restaurarDemonstracao();
        EstiloUi.alerta(Alert.AlertType.INFORMATION, "Demonstração", "Cenário inicial restaurado.");
    }

    private void entrarDemo(String email) {
        try {
            abrirTelaPerfil(sessao.getControleUsuario().login(email, "123"));
        } catch (Exception e) {
            sessao.restaurarDemonstracao();
            try {
                abrirTelaPerfil(sessao.getControleUsuario().login(email, "123"));
            } catch (Exception ex) {
                EstiloUi.alerta(Alert.AlertType.ERROR, "Erro no acesso demo", ex.getMessage());
            }
        }
    }

    private void abrirTelaPerfil(Usuario u) throws IOException {
        sessao.setUsuarioLogado(u);
        if (u.getPerfil() == PerfilUsuario.USUARIO) {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaUsuario.fxml");
        } else if (u.getPerfil() == PerfilUsuario.EMPRESA) {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaPedidos.fxml");
        } else {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEntregador.fxml");
        }
    }
}