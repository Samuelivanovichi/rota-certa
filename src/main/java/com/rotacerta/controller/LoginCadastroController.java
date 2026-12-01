package com.rotacerta.controller;

import com.rotacerta.App;
import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.BairroConquista;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.model.Usuario;
import com.rotacerta.service.SessaoService;
import com.rotacerta.service.UsuarioService;
import com.rotacerta.view.EstiloUi;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Locale;

// Tela de login e cadastro de Empresa, Cliente e Entregador
public class LoginCadastroController {

    @FXML private StackPane rootLoginPane;
    @FXML private VBox cardCentralLogin;
    @FXML private HBox boxCabecalhoLogin;
    @FXML private HBox boxDemoStrip;
    @FXML private Button btnCarregarDemo;
    @FXML private Label lblFeedbackAuth;
    @FXML private TabPane tabPaneAuth;

    @FXML private TextField txtLoginEntrar;
    @FXML private PasswordField txtSenhaEntrar;
    @FXML private Label lblErroEntrar;
    @FXML private Button btnEntrar;
    @FXML private Label lblQtdUsuarios;
    @FXML private ListView<Usuario> lstUsuariosRapidos;
    @FXML private Button btnEntrarSelecionado;

    @FXML private ComboBox<PerfilUsuario> cmbPerfilCadastro;
    @FXML private TextField txtNomeCadastro;
    @FXML private TextField txtLoginCadastro;
    @FXML private PasswordField txtSenhaCadastro;

    @FXML private VBox boxCamposEmpresa;
    @FXML private TextField txtCnpjEmpresa;
    @FXML private TextField txtEnderecoEmpresa;
    @FXML private ComboBox<BairroConquista> cmbBairroEmpresa;

    @FXML private VBox boxCamposCliente;
    @FXML private TextField txtTelefoneCliente;
    @FXML private TextField txtEnderecoCliente;
    @FXML private ComboBox<BairroConquista> cmbBairroCliente;

    @FXML private VBox boxCamposEntregador;
    @FXML private ComboBox<TipoVeiculo> cmbVeiculoEntregador;
    @FXML private TextField txtConsumoEntregador;
    @FXML private Spinner<Integer> spnCapacidadeEntregador;

    @FXML private Label lblErroCadastro;
    @FXML private Button btnConcluirCadastro;

    private SessaoService sessaoService = SessaoService.getInstance();

    @FXML
    public void initialize() {
        aplicarEstilosTela();
        configurarListaAcessoRapido();
        configurarFormularioCadastro();
        atualizarAcessoRapido();
    }

    private void aplicarEstilosTela() {
        EstiloUi.aplicarFundo(rootLoginPane, EstiloUi.COR_FUNDO_JANELA, 0);
        EstiloUi.aplicarPainelBranco(cardCentralLogin);
        EstiloUi.aplicarFundo(boxCabecalhoLogin, EstiloUi.COR_NAVY, 0);
        EstiloUi.aplicarFundo(boxDemoStrip, "#F8FAFC", 4);
        EstiloUi.aplicarBorda(boxDemoStrip, EstiloUi.COR_BORDA, 4, 1);

        EstiloUi.aplicarBotaoAmbar(btnCarregarDemo);
        EstiloUi.aplicarBotaoPrimario(btnEntrar);
        EstiloUi.aplicarBotaoSecundario(btnEntrarSelecionado);
        EstiloUi.aplicarBotaoVerde(btnConcluirCadastro);

        EstiloUi.estilizarSucessoLabel(lblFeedbackAuth);
        EstiloUi.estilizarErroLabel(lblErroEntrar);
        EstiloUi.estilizarErroLabel(lblErroCadastro);
    }

    private void configurarListaAcessoRapido() {
        lstUsuariosRapidos.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Usuario item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText("[" + item.getPerfil().getDescricao() + "] "
                            + item.getNome() + "  —  " + item.getResumoContextual());
                }
            }
        });

        lstUsuariosRapidos.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Usuario selecionado = lstUsuariosRapidos.getSelectionModel().getSelectedItem();
                if (selecionado != null) {
                    autenticarDireto(selecionado);
                }
            }
        });
    }

    private void configurarFormularioCadastro() {
        cmbPerfilCadastro.getItems().setAll(PerfilUsuario.values());
        cmbPerfilCadastro.setValue(PerfilUsuario.EMPRESA);
        cmbPerfilCadastro.valueProperty().addListener((obs, antigo, novoPerfil) ->
                atualizarVisibilidadeCampos(novoPerfil));
        atualizarVisibilidadeCampos(PerfilUsuario.EMPRESA);

        cmbBairroEmpresa.getItems().setAll(BairroConquista.values());
        cmbBairroEmpresa.setValue(BairroConquista.CENTRO);

        cmbBairroCliente.getItems().setAll(BairroConquista.values());
        cmbBairroCliente.setValue(BairroConquista.RECREIO);

        cmbVeiculoEntregador.getItems().setAll(TipoVeiculo.values());
        cmbVeiculoEntregador.setValue(TipoVeiculo.MOTO);
        cmbVeiculoEntregador.valueProperty().addListener((obs, antigo, novoTipo) ->
                atualizarCampoConsumoPorTipo(novoTipo));
        atualizarCampoConsumoPorTipo(TipoVeiculo.MOTO);

        spnCapacidadeEntregador.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 6));
    }

    private void atualizarCampoConsumoPorTipo(TipoVeiculo tipo) {
        if (tipo == null) {
            return;
        }
        if (tipo == TipoVeiculo.BICICLETA) {
            txtConsumoEntregador.setText("0.0");
            txtConsumoEntregador.setDisable(true);
        } else {
            txtConsumoEntregador.setDisable(false);
            txtConsumoEntregador.setText(String.format(Locale.ROOT, "%.1f", tipo.getConsumoPadraoKmPorLitro()));
        }
    }

    private void atualizarVisibilidadeCampos(PerfilUsuario perfil) {
        boolean isEmpresa = perfil == PerfilUsuario.EMPRESA;
        boolean isCliente = perfil == PerfilUsuario.CLIENTE;
        boolean isEntregador = perfil == PerfilUsuario.ENTREGADOR;

        boxCamposEmpresa.setVisible(isEmpresa);
        boxCamposEmpresa.setManaged(isEmpresa);
        boxCamposCliente.setVisible(isCliente);
        boxCamposCliente.setManaged(isCliente);
        boxCamposEntregador.setVisible(isEntregador);
        boxCamposEntregador.setManaged(isEntregador);
    }

    private void atualizarAcessoRapido() {
        ArrayList<Usuario> usuarios = sessaoService.getUsuarioService().listarTodosUsuarios();
        lblQtdUsuarios.setText(usuarios.size() + (usuarios.size() == 1 ? " usuário" : " usuários"));
        lstUsuariosRapidos.getItems().setAll(usuarios);
        btnEntrarSelecionado.setDisable(usuarios.isEmpty());
        if (!usuarios.isEmpty()) {
            lstUsuariosRapidos.getSelectionModel().selectFirst();
        }
    }

    private void autenticarDireto(Usuario usuario) {
        sessaoService.setUsuarioLogado(usuario);
        App.mostrarPainelPrincipal();
    }

    @FXML
    private void onEntrarComSelecionado() {
        ocultarMensagem(lblErroEntrar);
        Usuario selecionado = lstUsuariosRapidos.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            mostrarMensagem(lblErroEntrar, "Selecione um usuário da lista ou informe login e senha.");
            return;
        }
        autenticarDireto(selecionado);
    }

    @FXML
    private void onEntrar() {
        ocultarMensagem(lblErroEntrar);
        String login = txtLoginEntrar.getText();
        String senha = txtSenhaEntrar.getText();

        if (login == null || login.isBlank() || senha == null || senha.isBlank()) {
            mostrarMensagem(lblErroEntrar, "Informe seu login e senha para entrar.");
            return;
        }

        try {
            Usuario autenticado = sessaoService.getUsuarioService().autenticar(login, senha);
            autenticarDireto(autenticado);
        } catch (UsuarioNaoEncontradoException | SenhaIncorretaException ex) {
            mostrarMensagem(lblErroEntrar, ex.getMessage());
        }
    }

    @FXML
    private void onCadastrar() {
        ocultarMensagem(lblErroCadastro);
        PerfilUsuario perfil = cmbPerfilCadastro.getValue();
        String nome = txtNomeCadastro.getText();
        String login = txtLoginCadastro.getText();
        String senha = txtSenhaCadastro.getText();

        if (perfil == null || nome == null || nome.isBlank()
                || login == null || login.isBlank() || senha == null || senha.isBlank()) {
            mostrarMensagem(lblErroCadastro, "Preencha tipo de conta, nome, login e senha.");
            return;
        }

        try {
            UsuarioService usuarioService = sessaoService.getUsuarioService();
            Usuario criado;

            if (perfil == PerfilUsuario.EMPRESA) {
                BairroConquista bairro = cmbBairroEmpresa.getValue();
                if (bairro == null) {
                    mostrarMensagem(lblErroCadastro, "Selecione o bairro da empresa.");
                    return;
                }
                criado = usuarioService.cadastrarEmpresa(
                        nome, login, senha, txtCnpjEmpresa.getText(), txtEnderecoEmpresa.getText(), bairro);
            } else if (perfil == PerfilUsuario.CLIENTE) {
                BairroConquista bairro = cmbBairroCliente.getValue();
                String telefone = txtTelefoneCliente.getText();
                String endereco = txtEnderecoCliente.getText();
                if (telefone == null || telefone.isBlank() || endereco == null || endereco.isBlank() || bairro == null) {
                    mostrarMensagem(lblErroCadastro, "Informe telefone, endereço e bairro.");
                    return;
                }
                criado = usuarioService.cadastrarCliente(nome, login, senha, telefone, endereco, bairro, null);
            } else {
                TipoVeiculo veiculo = cmbVeiculoEntregador.getValue();
                Integer capacidade = spnCapacidadeEntregador.getValue();
                if (veiculo == null || capacidade == null || capacidade <= 0) {
                    mostrarMensagem(lblErroCadastro, "Selecione o veículo e a capacidade.");
                    return;
                }
                double consumo = parseConsumoSeguro(veiculo, txtConsumoEntregador.getText());
                criado = usuarioService.cadastrarEntregador(nome, login, senha, veiculo, consumo, capacidade, null);
            }

            autenticarDireto(criado);
        } catch (CadastroDuplicadoException | IllegalArgumentException ex) {
            mostrarMensagem(lblErroCadastro, ex.getMessage());
        }
    }

    private double parseConsumoSeguro(TipoVeiculo veiculo, String texto) {
        if (veiculo == TipoVeiculo.BICICLETA) {
            return 0.0;
        }
        try {
            double val = Double.parseDouble(texto.trim().replace(",", "."));
            if (val <= 0) {
                throw new IllegalArgumentException("O consumo (km/L) deve ser maior que zero.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Informe um número válido para o consumo (ex: 35.0).");
        }
    }

    @FXML
    private void onCarregarDemo() {
        sessaoService.getUsuarioService().carregarCenarioDemo(sessaoService.getEncomendaService());
        atualizarAcessoRapido();
        tabPaneAuth.getSelectionModel().select(0);
        mostrarMensagem(lblFeedbackAuth,
                "Cenário carregado! Papelaria Vitória (Centro), Kalunga (Candeias), 5 entregadores e 12 clientes.");
    }

    private void mostrarMensagem(Label label, String texto) {
        label.setText(texto);
        label.setVisible(true);
        label.setManaged(true);
    }

    private void ocultarMensagem(Label label) {
        label.setText("");
        label.setVisible(false);
        label.setManaged(false);
    }
}
