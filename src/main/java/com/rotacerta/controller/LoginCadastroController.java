package com.rotacerta.controller;

import com.rotacerta.App;
import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.model.Usuario;
import com.rotacerta.service.MapaConquistaData;
import com.rotacerta.service.SessaoService;
import com.rotacerta.service.UsuarioService;
import com.rotacerta.view.EstiloUi;
import com.rotacerta.view.PaletaCoresRota;
import com.rotacerta.view.PaletaCoresRota.OpcaoCor;
import com.rotacerta.view.SeletorEnderecoDialog;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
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
    @FXML private ComboBox<PontoMapa> cmbPontoBaseEmpresa;
    @FXML private Button btnBuscarPontoEmpresa;

    @FXML private VBox boxCamposCliente;
    @FXML private TextField txtTelefoneCliente;
    @FXML private ComboBox<PontoMapa> cmbPontoEnderecoCliente;
    @FXML private Button btnBuscarPontoCliente;

    @FXML private VBox boxCamposEntregador;
    @FXML private ComboBox<TipoVeiculo> cmbVeiculoEntregador;
    @FXML private TextField txtConsumoEntregador;
    @FXML private Spinner<Integer> spnCapacidadeEntregador;
    @FXML private ComboBox<OpcaoCor> cmbCorRotaEntregador;
    @FXML private HBox boxPreviaCorCadastro;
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
        EstiloUi.aplicarBotaoSecundario(btnBuscarPontoEmpresa);
        EstiloUi.aplicarBotaoSecundario(btnBuscarPontoCliente);
        EstiloUi.aplicarBotaoVerde(btnConcluirCadastro);

        EstiloUi.estilizarSucessoLabel(lblFeedbackAuth);
        EstiloUi.estilizarErroLabel(lblErroEntrar);
        EstiloUi.estilizarErroLabel(lblErroCadastro);

        boxPreviaCorCadastro.setPadding(new Insets(6, 10, 6, 10));
        EstiloUi.aplicarFundo(boxPreviaCorCadastro, "#F8FAFC", 4);
        EstiloUi.aplicarBorda(boxPreviaCorCadastro, EstiloUi.COR_BORDA, 4, 1);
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

        ArrayList<PontoMapa> pontos = MapaConquistaData.getPontosOrdenados();
        cmbPontoBaseEmpresa.getItems().setAll(pontos);
        cmbPontoEnderecoCliente.getItems().setAll(pontos);
        if (!pontos.isEmpty()) {
            PontoMapa pCentro = MapaConquistaData.buscarPorId(1);
            PontoMapa pRecreio = MapaConquistaData.buscarPorId(6);
            cmbPontoBaseEmpresa.setValue(pCentro != null ? pCentro : pontos.get(0));
            cmbPontoEnderecoCliente.setValue(pRecreio != null ? pRecreio : pontos.get(0));
        }

        cmbVeiculoEntregador.getItems().setAll(TipoVeiculo.values());
        cmbVeiculoEntregador.setValue(TipoVeiculo.MOTO);
        cmbVeiculoEntregador.valueProperty().addListener((obs, antigo, novoTipo) ->
                atualizarCampoConsumoPorTipo(novoTipo));
        atualizarCampoConsumoPorTipo(TipoVeiculo.MOTO);

        spnCapacidadeEntregador.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 5));

        PaletaCoresRota.configurarCombo(cmbCorRotaEntregador);
        PaletaCoresRota.atualizarPreviaRota(boxPreviaCorCadastro, cmbCorRotaEntregador.getValue());
        cmbCorRotaEntregador.valueProperty().addListener((obs, antigo, novaCor) ->
                PaletaCoresRota.atualizarPreviaRota(boxPreviaCorCadastro, novaCor));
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
            txtConsumoEntregador.setText(String.format(Locale.ROOT, "%.1f", tipo.getRendimentoKmPorLitro()));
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
    private void onBuscarPontoEmpresa() {
        PontoMapa escolha = SeletorEnderecoDialog.exibir(
                "Selecionar Ponto Base da Empresa", cmbPontoBaseEmpresa.getValue());
        if (escolha != null) {
            selecionarPontoNoCombo(cmbPontoBaseEmpresa, escolha);
        }
    }

    @FXML
    private void onBuscarPontoCliente() {
        PontoMapa escolha = SeletorEnderecoDialog.exibir(
                "Selecionar Endereço do Cliente", cmbPontoEnderecoCliente.getValue());
        if (escolha != null) {
            selecionarPontoNoCombo(cmbPontoEnderecoCliente, escolha);
        }
    }

    private void selecionarPontoNoCombo(ComboBox<PontoMapa> combo, PontoMapa ponto) {
        if (!combo.getItems().contains(ponto)) {
            combo.getItems().add(0, ponto);
        }
        combo.setValue(ponto);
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

        // Trata as excecoes de usuario nao encontrado ou senha incorreta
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
                PontoMapa base = cmbPontoBaseEmpresa.getValue();
                if (base == null) {
                    mostrarMensagem(lblErroCadastro, "Selecione o ponto base da empresa.");
                    return;
                }
                criado = usuarioService.cadastrarEmpresa(nome, login, senha, txtCnpjEmpresa.getText(), base);
            } else if (perfil == PerfilUsuario.CLIENTE) {
                PontoMapa endereco = cmbPontoEnderecoCliente.getValue();
                String telefone = txtTelefoneCliente.getText();
                if (telefone == null || telefone.isBlank() || endereco == null) {
                    mostrarMensagem(lblErroCadastro, "Informe o telefone e o endereço de entrega.");
                    return;
                }
                criado = usuarioService.cadastrarCliente(nome, login, senha, telefone, endereco, null);
            } else {
                TipoVeiculo veiculo = cmbVeiculoEntregador.getValue();
                Integer capacidade = spnCapacidadeEntregador.getValue();
                OpcaoCor cor = cmbCorRotaEntregador.getValue();
                if (veiculo == null || capacidade == null || capacidade <= 0 || cor == null) {
                    mostrarMensagem(lblErroCadastro, "Selecione veículo, capacidade positiva e cor da rota.");
                    return;
                }
                double consumoKmL = parseConsumoSeguro(veiculo, txtConsumoEntregador.getText());
                criado = usuarioService.cadastrarEntregador(
                        nome, login, senha, veiculo, consumoKmL, capacidade, cor.getHex(), null);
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
                throw new IllegalArgumentException("A média de consumo (km/L) deve ser maior que zero.");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Informe um número válido para a média em km/L (ex: 35.0).");
        }
    }

    @FXML
    private void onCarregarDemo() {
        sessaoService.getUsuarioService().carregarCenarioDemo(sessaoService.getEncomendaService());
        atualizarAcessoRapido();
        tabPaneAuth.getSelectionModel().select(0);
        mostrarMensagem(lblFeedbackAuth,
                "Cenário carregado! Papelaria Vitória (Centro), Kalunga (Boulevard), 5 entregadores e 12 clientes (4 sem vínculo: CL-1009 a CL-1012).");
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
