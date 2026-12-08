package com.rotacerta.view;

import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.Usuario;
import com.rotacerta.service.SessaoSistema;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;

import java.io.IOException;
import java.util.Optional;

public class TelaLoginCadastroController {
    @FXML private BorderPane raizPane;
    @FXML private Label lblNomeCad, lblExtraCad;
    @FXML private TextField txtEmailLogin, txtNomeCad, txtDocCad, txtTelCad, txtEmailCad, txtExtraCad;
    @FXML private PasswordField txtSenhaLogin, txtSenhaCad;
    @FXML private ComboBox<PerfilUsuario> cbPerfilCadastro;

    private SessaoSistema sessao;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();

        cbPerfilCadastro.getItems().addAll(PerfilUsuario.USUARIO, PerfilUsuario.EMPRESA, PerfilUsuario.ENTREGADOR);
        cbPerfilCadastro.getSelectionModel().select(PerfilUsuario.USUARIO);
        cbPerfilCadastro.valueProperty().addListener((obs, antigo, novoPerfil) -> atualizarLabels(novoPerfil));
    }

    private void atualizarLabels(PerfilUsuario perfil) {
        if (perfil == PerfilUsuario.EMPRESA) {
            lblNomeCad.setText("Razão Social / Nome da Empresa");
            lblExtraCad.setText("Endereço da empresa");
        } else if (perfil == PerfilUsuario.ENTREGADOR) {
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
            Usuario usuario = sessao.getControleUsuario().login(txtEmailLogin.getText(), txtSenhaLogin.getText());
            abrirTelaPerfil(usuario);
        } catch (UsuarioNaoEncontradoException | SenhaIncorretaException | IllegalArgumentException erro) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro ao entrar", erro.getMessage());
        } catch (IOException erro) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro de Navegação", "Não foi possível abrir a tela: " + erro.getMessage());
        }
    }

    @FXML
    private void handleRecuperarSenha() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Recuperar Senha");
        dialog.setHeaderText("Confirme seu e-mail e CPF/CNPJ para definir uma nova senha");
        ButtonType btnRedefinir = new ButtonType("Redefinir", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnRedefinir, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));

        TextField campoEmail = new TextField(txtEmailLogin.getText());
        TextField campoDocumento = new TextField();
        PasswordField campoNovaSenha = new PasswordField();

        grid.add(new Label("E-mail:"), 0, 0);
        grid.add(campoEmail, 1, 0);
        grid.add(new Label("CPF / CNPJ:"), 0, 1);
        grid.add(campoDocumento, 1, 1);
        grid.add(new Label("Nova senha:"), 0, 2);
        grid.add(campoNovaSenha, 1, 2);
        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> resposta = dialog.showAndWait();
        if (resposta.isPresent() && resposta.get() == btnRedefinir) {
            try {
                sessao.getControleUsuario().recuperarSenha(campoEmail.getText(), campoDocumento.getText(), campoNovaSenha.getText());
                EstiloUi.alerta(Alert.AlertType.INFORMATION, "Recuperar Senha", "Senha atualizada! Agora você já pode entrar.");
            } catch (UsuarioNaoEncontradoException | IllegalArgumentException erro) {
                EstiloUi.alerta(Alert.AlertType.WARNING, "Recuperar Senha", erro.getMessage());
            }
        }
    }

    @FXML
    private void handleCadastrar() {
        try {
            Usuario usuario = sessao.getControleUsuario().cadastrarUsuario(
                    cbPerfilCadastro.getValue(), txtNomeCad.getText(), txtDocCad.getText(),
                    txtTelCad.getText(), txtEmailCad.getText(), txtSenhaCad.getText(), txtExtraCad.getText());
            abrirTelaPerfil(usuario);
        } catch (CadastroDuplicadoException | IllegalArgumentException erro) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro no cadastro", erro.getMessage());
        } catch (IOException erro) {
            EstiloUi.alerta(Alert.AlertType.ERROR, "Erro de Navegação", "Não foi possível abrir a tela: " + erro.getMessage());
        }
    }

    @FXML
    private void handleDemoUsuario() {
        entrarDemo("ana@email.com");
    }

    @FXML
    private void handleDemoEmpresa() {
        entrarDemo("vitoria@rotacerta.com");
    }

    @FXML
    private void handleDemoEntregador() {
        entrarDemo("lucas@rotacerta.com");
    }

    @FXML
    private void handleRestaurarDemo() {
        sessao.restaurarDemonstracao();
        EstiloUi.alerta(Alert.AlertType.INFORMATION, "Demonstração", "Cenário inicial restaurado.");
    }

    private void entrarDemo(String email) {
        try {
            abrirTelaPerfil(sessao.getControleUsuario().login(email, "123"));
        } catch (UsuarioNaoEncontradoException | SenhaIncorretaException | IllegalArgumentException | IOException erro) {
            sessao.restaurarDemonstracao();
            try {
                abrirTelaPerfil(sessao.getControleUsuario().login(email, "123"));
            } catch (UsuarioNaoEncontradoException | SenhaIncorretaException | IllegalArgumentException | IOException segundoErro) {
                EstiloUi.alerta(Alert.AlertType.ERROR, "Erro no acesso demo", segundoErro.getMessage());
            }
        }
    }

    private void abrirTelaPerfil(Usuario usuario) throws IOException {
        sessao.setUsuarioLogado(usuario);
        if (usuario.getPerfil() == PerfilUsuario.USUARIO) {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaUsuario.fxml");
        } else if (usuario.getPerfil() == PerfilUsuario.EMPRESA) {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEmpresaPedidos.fxml");
        } else {
            TrocarTelaController.trocarTela(raizPane, "/com/rotacerta/TelaEntregador.fxml");
        }
    }
}