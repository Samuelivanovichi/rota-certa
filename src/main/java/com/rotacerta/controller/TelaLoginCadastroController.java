package com.rotacerta.controller;

import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.Usuario;
import com.rotacerta.util.EstiloUi;
import com.rotacerta.util.MaskUtil;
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
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.util.Optional;

// Tela 01 (Compartilhada): Login, Recuperacao de Senha e Cadastro com redirecionamento por perfil
public class TelaLoginCadastroController {
    @FXML private BorderPane raizPane;
    @FXML private VBox painelLateral;
    @FXML private VBox cardCentral;
    @FXML private Label lblMarca;
    @FXML private Label lblSubtitulo;
    @FXML private Label lblDescricaoSistema;
    @FXML private Label lblPerfisTitulo;
    @FXML private Label lblPerfisLista;
    @FXML private Label lblLimites;

    @FXML private TabPane tabPaneAuth;
    @FXML private TextField txtEmailLogin;
    @FXML private PasswordField txtSenhaLogin;
    @FXML private Label lblMensagemLogin;
    @FXML private Button btnEntrar;
    @FXML private Button btnRecuperarSenha;
    @FXML private Button btnDemoUsuario;
    @FXML private Button btnDemoEmpresa;
    @FXML private Button btnDemoEntregador;
    @FXML private Button btnRestaurarDemo;

    @FXML private ComboBox<PerfilUsuario> cbPerfilCadastro;
    @FXML private Label lblNomeCadastro;
    @FXML private TextField txtNomeCadastro;
    @FXML private Label lblDocumentoCadastro;
    @FXML private TextField txtDocumentoCadastro;
    @FXML private TextField txtTelefoneCadastro;
    @FXML private TextField txtEmailCadastro;
    @FXML private PasswordField txtSenhaCadastro;
    @FXML private Label lblExtraCadastro;
    @FXML private TextField txtExtraCadastro;
    @FXML private Label lblMensagemCadastro;
    @FXML private Button btnCadastrar;

    private SessaoSistema sessao;

    @FXML
    public void initialize() {
        sessao = SessaoSistema.getInstance();
        aplicarVisual();

        cbPerfilCadastro.getItems().addAll(
                PerfilUsuario.USUARIO,
                PerfilUsuario.EMPRESA,
                PerfilUsuario.ENTREGADOR
        );
        cbPerfilCadastro.getSelectionModel().select(PerfilUsuario.USUARIO);
        cbPerfilCadastro.valueProperty().addListener((obs, antigo, novo) -> atualizarCamposCadastro(novo));
        atualizarCamposCadastro(PerfilUsuario.USUARIO);

        MaskUtil.limitarTamanho(txtDocumentoCadastro, 20);
        MaskUtil.limitarTamanho(txtTelefoneCadastro, 20);
    }

    private void aplicarVisual() {
        EstiloUi.aplicarFundo(raizPane, EstiloUi.FUNDO_GERAL, 0);
        EstiloUi.aplicarFundo(painelLateral, EstiloUi.FUNDO_TOPO, 0);
        EstiloUi.aplicarCartao(cardCentral);

        lblMarca.setTextFill(Color.WHITE);
        lblSubtitulo.setTextFill(Color.web("#93C5FD"));
        lblDescricaoSistema.setTextFill(Color.web("#E2E8F0"));
        lblPerfisTitulo.setTextFill(Color.WHITE);
        lblPerfisLista.setTextFill(Color.web("#CBD5E1"));
        lblLimites.setTextFill(Color.web("#94A3B8"));

        EstiloUi.estilizarBotao(btnEntrar, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
        EstiloUi.estilizarBotaoContorno(btnRecuperarSenha, EstiloUi.BORDA_SUAVE, EstiloUi.TEXTO_ESCURO);
        EstiloUi.estilizarBotao(btnDemoUsuario, EstiloUi.VERDE_SUCESSO, Color.WHITE);
        EstiloUi.estilizarBotao(btnDemoEmpresa, EstiloUi.AZUL_PRIMARIO, Color.WHITE);
        EstiloUi.estilizarBotao(btnDemoEntregador, EstiloUi.LARANJA_ALERTA, Color.WHITE);
        EstiloUi.estilizarBotaoContorno(btnRestaurarDemo, EstiloUi.BORDA_SUAVE, EstiloUi.CINZA_BOTAO);
        EstiloUi.estilizarBotao(btnCadastrar, EstiloUi.VERDE_SUCESSO, Color.WHITE);

        lblMensagemLogin.setTextFill(EstiloUi.VERMELHO_ERRO);
        lblMensagemCadastro.setTextFill(EstiloUi.VERMELHO_ERRO);
    }

    private void atualizarCamposCadastro(PerfilUsuario perfil) {
        if (perfil == PerfilUsuario.EMPRESA) {
            lblNomeCadastro.setText("Razão Social / Nome da Empresa");
            txtNomeCadastro.setPromptText("Ex: Papelaria Central Ltda");
            lblDocumentoCadastro.setText("CNPJ");
            txtDocumentoCadastro.setPromptText("00.000.000/0001-00");
            lblExtraCadastro.setText("Endereço da empresa");
            txtExtraCadastro.setPromptText("Av. Brasil, 200 - Centro");
        } else if (perfil == PerfilUsuario.ENTREGADOR) {
            lblNomeCadastro.setText("Nome completo do entregador");
            txtNomeCadastro.setPromptText("Ex: Lucas Oliveira");
            lblDocumentoCadastro.setText("CPF");
            txtDocumentoCadastro.setPromptText("000.000.000-00");
            lblExtraCadastro.setText("Veículo utilizado");
            txtExtraCadastro.setPromptText("Ex: Moto Honda CG 160 / Carro");
        } else {
            lblNomeCadastro.setText("Nome completo");
            txtNomeCadastro.setPromptText("Ex: Ana Paula Souza");
            lblDocumentoCadastro.setText("CPF");
            txtDocumentoCadastro.setPromptText("000.000.000-00");
            lblExtraCadastro.setText("Endereço de entrega");
            txtExtraCadastro.setPromptText("Rua, número, bairro - Vitória da Conquista");
        }
    }

    @FXML
    private void handleEntrar() {
        lblMensagemLogin.setText("");
        try {
            Usuario usuario = sessao.getControleUsuario().login(
                    txtEmailLogin.getText(),
                    txtSenhaLogin.getText()
            );
            abrirTelaDoPerfil(usuario);
        } catch (UsuarioNaoEncontradoException | SenhaIncorretaException e) {
            lblMensagemLogin.setTextFill(EstiloUi.VERMELHO_ERRO);
            lblMensagemLogin.setText(e.getMessage());
        } catch (IOException e) {
            lblMensagemLogin.setTextFill(EstiloUi.VERMELHO_ERRO);
            lblMensagemLogin.setText("Erro ao abrir tela do perfil: " + e.getMessage());
        }
    }

    @FXML
    private void handleRecuperarSenha() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Recuperação de Senha");
        dialog.setHeaderText("Informe seu e-mail e o CPF/CNPJ cadastrado para definir uma nova senha");

        ButtonType btnSalvar = new ButtonType("Redefinir senha", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField campoEmail = new TextField(txtEmailLogin.getText());
        campoEmail.setPromptText("E-mail cadastrado");
        TextField campoDoc = new TextField();
        campoDoc.setPromptText("CPF ou CNPJ cadastrado");
        PasswordField campoNovaSenha = new PasswordField();
        campoNovaSenha.setPromptText("Nova senha");

        grid.add(new Label("E-mail:"), 0, 0);
        grid.add(campoEmail, 1, 0);
        grid.add(new Label("CPF / CNPJ:"), 0, 1);
        grid.add(campoDoc, 1, 1);
        grid.add(new Label("Nova senha:"), 0, 2);
        grid.add(campoNovaSenha, 1, 2);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> resultado = dialog.showAndWait();
        if (resultado.isPresent() && resultado.get() == btnSalvar) {
            try {
                sessao.getControleUsuario().recuperarSenha(
                        campoEmail.getText(),
                        campoDoc.getText(),
                        campoNovaSenha.getText()
                );
                lblMensagemLogin.setTextFill(EstiloUi.VERDE_SUCESSO);
                lblMensagemLogin.setText("Senha redefinida com sucesso! Você já pode entrar.");
                txtEmailLogin.setText(campoEmail.getText());
                txtSenhaLogin.clear();
            } catch (UsuarioNaoEncontradoException | IllegalArgumentException e) {
                EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Recuperação de Senha", e.getMessage());
            }
        }
    }

    @FXML
    private void handleCadastrar() {
        lblMensagemCadastro.setText("");
        PerfilUsuario perfil = cbPerfilCadastro.getValue();
        String email = MaskUtil.limparEspacos(txtEmailCadastro.getText());
        if (!MaskUtil.emailValido(email)) {
            lblMensagemCadastro.setText("Informe um e-mail válido (ex: nome@dominio.com).");
            return;
        }
        try {
            Usuario novo = sessao.getControleUsuario().cadastrarUsuario(
                    perfil,
                    txtNomeCadastro.getText(),
                    txtDocumentoCadastro.getText(),
                    txtTelefoneCadastro.getText(),
                    email,
                    txtSenhaCadastro.getText(),
                    txtExtraCadastro.getText()
            );
            abrirTelaDoPerfil(novo);
        } catch (CadastroDuplicadoException | IllegalArgumentException e) {
            lblMensagemCadastro.setText(e.getMessage());
        } catch (IOException e) {
            lblMensagemCadastro.setText("Erro ao abrir tela após cadastro: " + e.getMessage());
        }
    }

    @FXML
    private void handleDemoUsuario() {
        entrarComDemo("ana@email.com");
    }

    @FXML
    private void handleDemoEmpresa() {
        entrarComDemo("vitoria@rotacerta.com");
    }

    @FXML
    private void handleDemoEntregador() {
        entrarComDemo("lucas@rotacerta.com");
    }

    @FXML
    private void handleRestaurarDemo() {
        sessao.restaurarDemonstracao();
        lblMensagemLogin.setTextFill(EstiloUi.VERDE_SUCESSO);
        lblMensagemLogin.setText("Cenário inicial de demonstração restaurado com sucesso.");
    }

    private void entrarComDemo(String email) {
        try {
            Usuario u = sessao.getControleUsuario().login(email, "123");
            abrirTelaDoPerfil(u);
        } catch (Exception e) {
            // se a conta demo foi apagada ou alterada, restaura automaticamente
            sessao.restaurarDemonstracao();
            try {
                Usuario u = sessao.getControleUsuario().login(email, "123");
                abrirTelaDoPerfil(u);
            } catch (Exception ex) {
                lblMensagemLogin.setTextFill(EstiloUi.VERMELHO_ERRO);
                lblMensagemLogin.setText("Não foi possível entrar na conta demo: " + ex.getMessage());
            }
        }
    }

    private void abrirTelaDoPerfil(Usuario usuario) throws IOException {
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
