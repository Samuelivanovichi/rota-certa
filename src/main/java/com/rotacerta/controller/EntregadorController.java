package com.rotacerta.controller;

import com.rotacerta.exception.EntregadorIndisponivelException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.service.EncomendaService.OfertaLoja;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import com.rotacerta.view.MapaCanvasRenderer;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.Locale;

// Tela do entregador: rota atual e ofertas abertas do Rota Certa
public class EntregadorController {

    private static final double PRECO_COMBUSTIVEL_REF = 5.89;

    @FXML private Label lblTituloEntregador;
    @FXML private Label lblCorRotaPill;
    @FXML private Label lblCodigoVinculoEntregador;
    @FXML private Button btnCopiarCodigoEntregador;
    @FXML private Label lblInfoFrotaEntregador;
    @FXML private ToggleButton tglDisponivel;

    @FXML private VBox cardMapaEntregador;
    @FXML private Label lblZoomEntregador;
    @FXML private Button btnZoomMenosEnt;
    @FXML private Button btnZoomMaisEnt;
    @FXML private Button btnResetarZoomEnt;
    @FXML private Pane containerMapaEntregador;

    @FXML private TabPane tabPaneEntregador;
    @FXML private Tab tabMinhaRota;
    @FXML private Tab tabMuralRotaCerta;

    @FXML private VBox cardProgressoRota;
    @FXML private Label lblProgressoTexto;
    @FXML private ProgressBar progressEntregas;
    @FXML private Label lblMetricasRotaEntregador;

    @FXML private VBox boxParadaAtual;
    @FXML private Label lblParadaAtualTitulo;
    @FXML private Label lblParadaAtualDetalhes;
    @FXML private TextField txtCodigoValidacao;
    @FXML private Label lblErroValidacao;
    @FXML private Button btnValidarEntrega;

    @FXML private VBox cardSequenciaParadas;
    @FXML private VBox boxListaParadas;

    @FXML private Button btnAtualizarMural;
    @FXML private VBox boxOfertasRotaCerta;

    private SessaoService sessaoService = SessaoService.getInstance();
    private MapaCanvasRenderer mapaRenderer = new MapaCanvasRenderer();

    private Entregador entregadorLogado;
    private Encomenda paradaAtual;

    @FXML
    public void initialize() {
        entregadorLogado = sessaoService.getEntregadorLogado();
        if (entregadorLogado == null) {
            throw new IllegalStateException("Tela Minha Rota exige perfil ENTREGADOR.");
        }

        aplicarEstilos();

        mapaRenderer.vincularAoContainer(containerMapaEntregador);
        mapaRenderer.zoomProperty().addListener((obs, o, z) ->
                lblZoomEntregador.setText(String.format("Zoom: %.0f%%", z.doubleValue() * 100.0)));

        lblTituloEntregador.setText(entregadorLogado.getNome());
        lblCorRotaPill.setText("Rota " + entregadorLogado.getCorRotaHex());
        EstiloUi.estilizarBadge(lblCorRotaPill, entregadorLogado.getCorRotaHex(), "#FFFFFF");

        lblCodigoVinculoEntregador.setText(entregadorLogado.getCodigoVinculo());
        EstiloUi.estilizarPillCodigo(lblCodigoVinculoEntregador);

        atualizarResumoFrotaEntregador();
        atualizarToggleDisponibilidade();
        atualizarRotaEMapa();
        renderizarMuralRotaCerta();
    }

    private void aplicarEstilos() {
        EstiloUi.aplicarPainelBranco(cardMapaEntregador);
        EstiloUi.aplicarPainelBranco(cardProgressoRota);
        EstiloUi.aplicarPainelBranco(boxParadaAtual);
        EstiloUi.aplicarPainelBranco(cardSequenciaParadas);

        EstiloUi.aplicarBotaoSecundario(btnCopiarCodigoEntregador);
        EstiloUi.aplicarBotaoSecundario(btnZoomMenosEnt);
        EstiloUi.aplicarBotaoSecundario(btnZoomMaisEnt);
        EstiloUi.aplicarBotaoSecundario(btnResetarZoomEnt);
        EstiloUi.aplicarBotaoVerde(btnValidarEntrega);
        EstiloUi.aplicarBotaoSecundario(btnAtualizarMural);

        EstiloUi.estilizarErroLabel(lblErroValidacao);
    }

    private void atualizarResumoFrotaEntregador() {
        StringBuilder empresasStr = new StringBuilder();
        for (String empId : entregadorLogado.getEmpresasVinculadasIds()) {
            if (empresasStr.length() > 0) {
                empresasStr.append(", ");
            }
            Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            empresasStr.append(emp != null ? emp.getNome() : empId);
        }

        String vinculoTexto = empresasStr.length() == 0
                ? "Sem vínculo fixo com lojas"
                : "Lojas vinculadas: " + empresasStr;

        String consumoTxt = entregadorLogado.getVeiculo() == TipoVeiculo.BICICLETA
                ? "0 km/L"
                : String.format(Locale.ROOT, "%.1f km/L", entregadorLogado.getConsumoKmPorLitro());

        lblInfoFrotaEntregador.setText(
                entregadorLogado.getVeiculo().getDescricao()
                        + " (" + consumoTxt + " • "
                        + String.format("%.0f km/h", entregadorLogado.getVeiculo().getVelocidadeMediaKmH()) + ")"
                        + " • Cap. " + entregadorLogado.getCapacidadeMaxima()
                        + " • " + vinculoTexto);
    }

    private void atualizarToggleDisponibilidade() {
        EstiloUi.estilizarToggleDisponivel(tglDisponivel, entregadorLogado.isDisponivel());
    }

    @FXML
    private void onCopiarCodigoVinculo() {
        ClipboardContent content = new ClipboardContent();
        content.putString(entregadorLogado.getCodigoVinculo());
        Clipboard.getSystemClipboard().setContent(content);
        MainController.notificar(
                "Código " + entregadorLogado.getCodigoVinculo() + " copiado! Compartilhe com as lojas.",
                MainController.TipoToast.INFO);
    }

    @FXML
    private void onAlternarDisponibilidade() {
        boolean novoEstado = tglDisponivel.isSelected();
        try {
            sessaoService.getUsuarioService().atualizarDisponibilidadeEntregador(
                    entregadorLogado.getId(), novoEstado);
            atualizarToggleDisponibilidade();
            MainController.atualizarCardSessao();
            MainController.notificar(
                    "Status alterado para: " + (novoEstado ? "Disponível" : "Indisponível") + ".",
                    MainController.TipoToast.INFO);
        } catch (UsuarioNaoEncontradoException ex) {
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Erro", ex.getMessage());
        }
    }

    @FXML
    private void onAtualizarMural() {
        renderizarMuralRotaCerta();
        MainController.notificar("Entregas disponíveis no Rota Certa atualizadas.", MainController.TipoToast.INFO);
    }

    @FXML
    private void onAumentarZoom() {
        mapaRenderer.aplicarZoomNoCentro(1.3);
    }

    @FXML
    private void onDiminuirZoom() {
        mapaRenderer.aplicarZoomNoCentro(0.77);
    }

    @FXML
    private void onResetarZoom() {
        mapaRenderer.resetarVisualizacao();
    }

    private void atualizarRotaEMapa() {
        ArrayList<Encomenda> todas = sessaoService.getEncomendaService().listarPorEntregador(entregadorLogado.getId());
        ArrayList<Encomenda> todasDoEntregador = new ArrayList<>();
        boolean possuiEmRota = false;

        for (Encomenda e : todas) {
            if (e.getStatus() == StatusEntrega.EM_ROTA || e.getStatus() == StatusEntrega.ENTREGUE) {
                todasDoEntregador.add(e);
                if (e.getStatus() == StatusEntrega.EM_ROTA) {
                    possuiEmRota = true;
                }
            }
        }
        ordenarEncomendasPorId(todasDoEntregador);

        ArrayList<Encomenda> atribuidas;
        if (possuiEmRota && todasDoEntregador.size() > entregadorLogado.getCapacidadeMaxima()) {
            atribuidas = new ArrayList<>();
            for (Encomenda e : todasDoEntregador) {
                if (e.getStatus() == StatusEntrega.EM_ROTA) {
                    atribuidas.add(e);
                }
            }
        } else {
            atribuidas = todasDoEntregador;
        }

        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();
        ArrayList<Entregador> somenteEle = new ArrayList<>();
        somenteEle.add(entregadorLogado);

        if (atribuidas.isEmpty()) {
            this.paradaAtual = null;
            mapaRenderer.configurarDados(
                    sessaoService.getGrafoConquista(),
                    null,
                    new ArrayList<>(),
                    clientes,
                    somenteEle);
            mapaRenderer.setRotasVisiveis(new ArrayList<>());
            mapaRenderer.setCodigoParadaDestacada(null);

            progressEntregas.setProgress(0.0);
            lblProgressoTexto.setText("0 de 0 entregas atribuídas");
            lblMetricasRotaEntregador.setText("Nenhuma rota ativa. Confira a aba 'Entregas Rota Certa' ou aguarde despacho.");
            lblParadaAtualTitulo.setText("Sem Parada Ativa");
            lblParadaAtualDetalhes.setText("Você não possui entregas em rota no momento.");
            txtCodigoValidacao.setDisable(true);
            btnValidarEntrega.setDisable(true);

            Label semParadas = new Label("Sem paradas atribuídas.");
            semParadas.setTextFill(Color.web("#4B5563"));
            semParadas.setFont(Font.font("System", 12));
            boxListaParadas.getChildren().setAll(semParadas);
            return;
        }

        ArrayList<String> idsEmpresas = new ArrayList<>();
        for (Encomenda enc : atribuidas) {
            if (!idsEmpresas.contains(enc.getEmpresaId())) {
                idsEmpresas.add(enc.getEmpresaId());
            }
        }

        ArrayList<RotaEntregador> rotasDoEntregador = new ArrayList<>();
        ArrayList<Encomenda> sequenciaTotalParadas = new ArrayList<>();
        Empresa empresaPrincipal = null;

        for (String empId : idsEmpresas) {
            Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            if (emp == null) {
                continue;
            }
            if (empresaPrincipal == null) {
                empresaPrincipal = emp;
            }
            ArrayList<Encomenda> pedidosDaLoja = new ArrayList<>();
            for (Encomenda enc : atribuidas) {
                if (empId.equals(enc.getEmpresaId())) {
                    pedidosDaLoja.add(enc);
                }
            }
            RotaEntregador rota = sessaoService.getOtimizadorRota().otimizar(
                    emp, entregadorLogado, pedidosDaLoja, clientes, PRECO_COMBUSTIVEL_REF);
            rotasDoEntregador.add(rota);
            sequenciaTotalParadas.addAll(rota.getEncomendasOrdenadas());
        }

        int concluidas = 0;
        Encomenda primeiraEmRota = null;
        for (Encomenda e : sequenciaTotalParadas) {
            if (e.getStatus() == StatusEntrega.ENTREGUE) {
                concluidas++;
            } else if (e.getStatus() == StatusEntrega.EM_ROTA && primeiraEmRota == null) {
                primeiraEmRota = e;
            }
        }
        int total = sequenciaTotalParadas.size();
        double progresso = total == 0 ? 0.0 : (double) concluidas / total;

        progressEntregas.setProgress(progresso);
        lblProgressoTexto.setText(String.format("%d de %d entregas concluídas (%.0f%%)",
                concluidas, total, progresso * 100.0));

        double kmTotal = 0.0;
        double minTotal = 0.0;
        for (RotaEntregador rota : rotasDoEntregador) {
            kmTotal += rota.getDistanciaTotalKm();
            minTotal += rota.getTempoEstimadoMin();
        }
        lblMetricasRotaEntregador.setText(String.format(
                "Extensão pelas ruas: %.2f km • Tempo estimado: %.0f min", kmTotal, minTotal));

        this.paradaAtual = primeiraEmRota;

        mapaRenderer.configurarDados(
                sessaoService.getGrafoConquista(),
                empresaPrincipal,
                sequenciaTotalParadas,
                clientes,
                somenteEle);
        mapaRenderer.setRotasVisiveis(rotasDoEntregador);
        mapaRenderer.setCodigoParadaDestacada(paradaAtual == null ? null : paradaAtual.getCodigoEntrega());

        atualizarCardParadaAtual(sequenciaTotalParadas);
        renderizarListaSequencial(sequenciaTotalParadas);
    }

    private void ordenarEncomendasPorId(ArrayList<Encomenda> lista) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).getId().compareTo(lista.get(j).getId()) > 0) {
                    Encomenda aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }
    }

    private void renderizarMuralRotaCerta() {
        ArrayList<OfertaLoja> ofertas = sessaoService.getEncomendaService()
                .listarEntregasPublicadasParaEntregador(entregadorLogado);

        int totalLotes = ofertas.size();
        tabMuralRotaCerta.setText("Entregas Rota Certa (" + totalLotes + ")");
        boxOfertasRotaCerta.getChildren().clear();

        if (ofertas.isEmpty()) {
            VBox vazio = new VBox(8);
            vazio.setPadding(new Insets(12));
            EstiloUi.aplicarPainelBranco(vazio);

            Label lbl = new Label("Não há novas entregas abertas no Rota Certa para você no momento.");
            lbl.setTextFill(Color.web("#4B5563"));
            lbl.setFont(Font.font("System", 12));
            lbl.setWrapText(true);
            vazio.getChildren().add(lbl);
            boxOfertasRotaCerta.getChildren().add(vazio);
            return;
        }

        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();
        ArrayList<Entregador> somenteEle = new ArrayList<>();
        somenteEle.add(entregadorLogado);

        int jaEmRota = sessaoService.getEncomendaService().contarEmRotaPorEntregador(entregadorLogado.getId());
        int vagasDisponiveis = Math.max(0, entregadorLogado.getCapacidadeMaxima() - jaEmRota);

        for (OfertaLoja oferta : ofertas) {
            String empId = oferta.getEmpresaId();
            Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            if (emp == null) {
                continue;
            }

            ArrayList<Encomenda> todasDoLote = oferta.getEncomendas();
            int qtdAceitavel = vagasDisponiveis > 0
                    ? Math.min(todasDoLote.size(), vagasDisponiveis)
                    : Math.min(todasDoLote.size(), entregadorLogado.getCapacidadeMaxima());

            ArrayList<Encomenda> subLote = new ArrayList<>();
            for (int i = 0; i < qtdAceitavel; i++) {
                subLote.add(todasDoLote.get(i));
            }

            RotaEntregador previa = sessaoService.getOtimizadorRota().otimizar(
                    emp, entregadorLogado, subLote, clientes, PRECO_COMBUSTIVEL_REF);

            VBox card = new VBox(8);
            card.setPadding(new Insets(12));
            EstiloUi.aplicarPainelComFaixaLateral(card, "#B45309");

            Label lblLoja = new Label(emp.getNome());
            lblLoja.setFont(Font.font("System", FontWeight.BOLD, 14));
            lblLoja.setTextFill(Color.web("#111827"));

            Label lblQtd = EstiloUi.criarBadge(
                    subLote.size() + (subLote.size() == 1 ? " entrega" : " entregas"),
                    "#FEF3C7", "#92400E");

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            HBox topo = new HBox(8, lblLoja, sp, lblQtd);
            topo.setAlignment(Pos.CENTER_LEFT);

            Label lblSaida = new Label("Saída / Retirada: " + emp.getPontoBase().toString());
            lblSaida.setFont(Font.font("System", FontWeight.BOLD, 12));
            lblSaida.setTextFill(Color.web("#1F2937"));
            lblSaida.setWrapText(true);

            ArrayList<String> destinosUnicos = new ArrayList<>();
            for (Encomenda e : subLote) {
                Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(e.getClienteId());
                if (cli != null) {
                    String textoDest = cli.getPontoEndereco().getNome() + " (" + cli.getPontoEndereco().getBairro() + ")";
                    if (!destinosUnicos.contains(textoDest)) {
                        destinosUnicos.add(textoDest);
                    }
                }
            }
            String bairrosDestino = String.join(" • ", destinosUnicos);

            Label lblInfo = new Label(String.format(
                    "Trajeto estimado: %.2f km • %.0f min • Combustível est.: R$ %.2f\nDestinos: %s",
                    previa.getDistanciaTotalKm(), previa.getTempoEstimadoMin(),
                    previa.getCustoCombustivel(), bairrosDestino));
            lblInfo.setTextFill(Color.web("#4B5563"));
            lblInfo.setFont(Font.font("System", 12));
            lblInfo.setWrapText(true);

            Button btnVerMapa = new Button("Ver Rota no Mapa");
            EstiloUi.aplicarBotaoSecundario(btnVerMapa);
            btnVerMapa.setOnAction(e -> {
                mapaRenderer.configurarDados(
                        sessaoService.getGrafoConquista(),
                        emp,
                        subLote,
                        clientes,
                        somenteEle);
                ArrayList<RotaEntregador> previaLista = new ArrayList<>();
                previaLista.add(previa);
                mapaRenderer.setRotasVisiveis(previaLista);
                mapaRenderer.setCodigoParadaDestacada(null);
                MainController.notificar("Visualizando prévia da rota de " + emp.getNome() + " no mapa.",
                        MainController.TipoToast.INFO);
            });

            Button btnConfirmar = new Button(
                    vagasDisponiveis > 0 ? "Confirmar Entrega" : "Capacidade Cheia");
            EstiloUi.aplicarBotaoVerde(btnConfirmar);
            btnConfirmar.setDisable(vagasDisponiveis <= 0);
            HBox.setHgrow(btnConfirmar, Priority.ALWAYS);
            btnConfirmar.setMaxWidth(Double.MAX_VALUE);
            btnConfirmar.setOnAction(e -> {
                try {
                    int aceitas = sessaoService.getEncomendaService()
                            .aceitarEntregaPublicada(empId, entregadorLogado, subLote);
                    if (aceitas > 0) {
                        atualizarRotaEMapa();
                        renderizarMuralRotaCerta();
                        tabPaneEntregador.getSelectionModel().select(tabMinhaRota);
                        MainController.notificar(
                                "Entrega confirmada! " + aceitas + " parada(s) de " + emp.getNome()
                                        + " adicionada(s) à sua rota.",
                                MainController.TipoToast.SUCESSO);
                    } else {
                        renderizarMuralRotaCerta();
                        MainController.notificar("Esta entrega já foi confirmada por outro entregador.",
                                MainController.TipoToast.INFO);
                    }
                } catch (EntregadorIndisponivelException ex) {
                    MainController.notificar(ex.getMessage(), MainController.TipoToast.ERRO);
                    EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Indisponível", ex.getMessage());
                }
            });

            Button btnRecusar = new Button("Recusar");
            EstiloUi.aplicarBotaoPerigo(btnRecusar);
            btnRecusar.setOnAction(e -> {
                sessaoService.getEncomendaService()
                        .recusarEntregaPublicada(entregadorLogado.getId(), empId);
                renderizarMuralRotaCerta();
                atualizarRotaEMapa();
                MainController.notificar("Entrega de " + emp.getNome() + " recusada.",
                        MainController.TipoToast.INFO);
            });

            HBox acoes = new HBox(8, btnConfirmar, btnRecusar);
            card.getChildren().addAll(topo, lblSaida, lblInfo, btnVerMapa, new Separator(), acoes);
            boxOfertasRotaCerta.getChildren().add(card);
        }
    }

    private void atualizarCardParadaAtual(ArrayList<Encomenda> sequencia) {
        ocultarErroValidacao();
        if (paradaAtual == null) {
            lblParadaAtualTitulo.setText("Rota Concluída!");
            lblParadaAtualDetalhes.setText("Todas as suas paradas atribuídas já foram entregues.");
            txtCodigoValidacao.clear();
            txtCodigoValidacao.setDisable(true);
            btnValidarEntrega.setDisable(true);
            return;
        }

        int numeroParada = sequencia.indexOf(paradaAtual) + 1;
        Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(paradaAtual.getClienteId());
        String nomeCliente = cli != null ? cli.getNome() : "Destinatário";
        String ponto = cli != null ? cli.getPontoEndereco().toString() : "Vitória da Conquista";
        String tel = cli != null ? cli.getTelefone() : "—";

        lblParadaAtualTitulo.setText("Parada Atual (#" + numeroParada + ") — " + nomeCliente);
        lblParadaAtualDetalhes.setText(
                "Encomenda: " + paradaAtual.getNome()
                        + "\nDestino: " + ponto
                        + "\nTelefone do cliente: " + tel);

        txtCodigoValidacao.setDisable(false);
        btnValidarEntrega.setDisable(false);
    }

    private void renderizarListaSequencial(ArrayList<Encomenda> sequencia) {
        boxListaParadas.getChildren().clear();
        for (int i = 0; i < sequencia.size(); i++) {
            Encomenda enc = sequencia.get(i);
            Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(enc.getClienteId());
            boolean isAtual = enc.equals(paradaAtual);
            boolean isEntregue = enc.getStatus() == StatusEntrega.ENTREGUE;

            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(8));
            EstiloUi.aplicarFundo(row, isAtual ? "#ECFEFF" : "#F8FAFC", 5);
            EstiloUi.aplicarBorda(row, isAtual ? "#0F4C5C" : "#CBD5E1", 5, isAtual ? 1.5 : 1.0);

            String corBolinha = isEntregue ? "#475569" : entregadorLogado.getCorRotaHex();
            StackPane num = EstiloUi.criarMarcadorNumerado(i + 1, corBolinha);

            String nomeCli = cli != null ? cli.getNome() : "Cliente";
            String pontoStr = cli != null ? cli.getPontoEndereco().toString() : "—";

            Label lblNomeCli = new Label(nomeCli);
            lblNomeCli.setFont(Font.font("System", FontWeight.BOLD, 12));
            lblNomeCli.setTextFill(Color.web("#1F2937"));

            Label lblDet = new Label(enc.getNome() + " • " + pontoStr);
            lblDet.setTextFill(Color.web("#4B5563"));
            lblDet.setFont(Font.font("System", 11.5));
            lblDet.setWrapText(true);

            VBox info = new VBox(2, lblNomeCli, lblDet);
            HBox.setHgrow(info, Priority.ALWAYS);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.NEVER);

            Label badge;
            if (isEntregue) {
                badge = EstiloUi.criarBadge("ENTREGUE ✓", "#E2E8F0", "#334155");
            } else if (isAtual) {
                badge = EstiloUi.criarBadge("ATUAL", "#DBEAFE", "#1E40AF");
            } else {
                badge = EstiloUi.criarBadge("PRÓXIMA", "#FEF3C7", "#92400E");
            }

            row.getChildren().addAll(num, info, spacer, badge);
            boxListaParadas.getChildren().add(row);
        }
    }

    @FXML
    private void onValidarEntrega() {
        if (paradaAtual == null) {
            return;
        }
        String codigoDigitado = txtCodigoValidacao.getText();
        if (codigoDigitado == null || codigoDigitado.isBlank()) {
            mostrarErroValidacao("Digite o código de entrega informado pelo destinatário (formato RC-XXXX).");
            return;
        }

        boolean ok = sessaoService.getEncomendaService()
                .validarEConcluirEntrega(paradaAtual.getId(), codigoDigitado);

        if (ok) {
            String codigoConcluido = paradaAtual.getCodigoEntrega();
            txtCodigoValidacao.clear();
            ocultarErroValidacao();
            atualizarRotaEMapa();
            MainController.notificar(
                    "Entrega " + codigoConcluido + " validada e concluída.",
                    MainController.TipoToast.SUCESSO);
        } else {
            mostrarErroValidacao("Código inválido para esta parada. Confira o código RC-XXXX com o cliente.");
            txtCodigoValidacao.requestFocus();
            txtCodigoValidacao.selectAll();
        }
    }

    private void mostrarErroValidacao(String msg) {
        lblErroValidacao.setText(msg);
        lblErroValidacao.setVisible(true);
        lblErroValidacao.setManaged(true);
    }

    private void ocultarErroValidacao() {
        lblErroValidacao.setText("");
        lblErroValidacao.setVisible(false);
        lblErroValidacao.setManaged(false);
    }
}
