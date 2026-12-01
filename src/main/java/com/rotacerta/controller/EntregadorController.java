package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Controller da tela do entregador ("Minha Rota" e entregas abertas no Rota Certa).
 */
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

    private final SessaoService sessaoService = SessaoService.getInstance();
    private final MapaCanvasRenderer mapaRenderer = new MapaCanvasRenderer();

    private Entregador entregadorLogado;
    private Encomenda paradaAtual;

    @FXML
    public void initialize() {
        entregadorLogado = sessaoService.getEntregadorLogado()
                .orElseThrow(() -> new IllegalStateException("Tela Minha Rota exige perfil ENTREGADOR."));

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
            Optional<Empresa> optEmp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            empresasStr.append(optEmp.isPresent() ? optEmp.get().getNome() : empId);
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
        sessaoService.getUsuarioService().atualizarDisponibilidadeEntregador(
                entregadorLogado.getId(), novoEstado);
        atualizarToggleDisponibilidade();
        MainController.atualizarCardSessao();
        MainController.notificar(
                "Status alterado para: " + (novoEstado ? "Disponível" : "Indisponível") + ".",
                MainController.TipoToast.INFO);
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
        List<Encomenda> todas = sessaoService.getEncomendaService().listarPorEntregador(entregadorLogado.getId());
        List<Encomenda> todasDoEntregador = new ArrayList<>();
        boolean possuiEmRota = false;

        for (Encomenda e : todas) {
            if (e.getStatus() == StatusEntrega.EM_ROTA || e.getStatus() == StatusEntrega.ENTREGUE) {
                todasDoEntregador.add(e);
                if (e.getStatus() == StatusEntrega.EM_ROTA) {
                    possuiEmRota = true;
                }
            }
        }
        todasDoEntregador.sort(Comparator.comparing(Encomenda::getId));

        List<Encomenda> atribuidas;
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

        Map<String, Cliente> clientesPorId = sessaoService.getUsuarioService().getMapaClientesPorId();
        Map<String, Entregador> entregadoresMap = Map.of(entregadorLogado.getId(), entregadorLogado);

        if (atribuidas.isEmpty()) {
            this.paradaAtual = null;
            mapaRenderer.configurarDados(
                    sessaoService.getGrafoConquista(),
                    null,
                    List.of(),
                    clientesPorId,
                    entregadoresMap);
            mapaRenderer.setRotasVisiveis(List.of());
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

        Map<String, List<Encomenda>> porEmpresa = new LinkedHashMap<>();
        for (Encomenda enc : atribuidas) {
            String empId = enc.getEmpresaId();
            if (!porEmpresa.containsKey(empId)) {
                porEmpresa.put(empId, new ArrayList<>());
            }
            porEmpresa.get(empId).add(enc);
        }

        List<RotaEntregador> rotasDoEntregador = new ArrayList<>();
        List<Encomenda> sequenciaTotalParadas = new ArrayList<>();
        Empresa empresaPrincipal = null;

        for (Map.Entry<String, List<Encomenda>> entry : porEmpresa.entrySet()) {
            Optional<Empresa> optEmp = sessaoService.getUsuarioService().buscarEmpresaPorId(entry.getKey());
            if (optEmp.isEmpty()) {
                continue;
            }
            Empresa emp = optEmp.get();
            if (empresaPrincipal == null) {
                empresaPrincipal = emp;
            }
            RotaEntregador rota = sessaoService.getOtimizadorRota().otimizar(
                    emp,
                    entregadorLogado,
                    entry.getValue(),
                    clientesPorId,
                    PRECO_COMBUSTIVEL_REF);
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
                clientesPorId,
                entregadoresMap);
        mapaRenderer.setRotasVisiveis(rotasDoEntregador);
        mapaRenderer.setCodigoParadaDestacada(paradaAtual == null ? null : paradaAtual.getCodigoEntrega());

        atualizarCardParadaAtual(sequenciaTotalParadas, clientesPorId);
        renderizarListaSequencial(sequenciaTotalParadas, clientesPorId);
    }

    private void renderizarMuralRotaCerta() {
        Map<String, List<Encomenda>> ofertasPorEmpresa = sessaoService.getEncomendaService()
                .listarEntregasPublicadasParaEntregador(entregadorLogado);

        int totalLotes = ofertasPorEmpresa.size();
        tabMuralRotaCerta.setText("Entregas Rota Certa (" + totalLotes + ")");
        boxOfertasRotaCerta.getChildren().clear();

        if (ofertasPorEmpresa.isEmpty()) {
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

        Map<String, Cliente> clientesPorId = sessaoService.getUsuarioService().getMapaClientesPorId();
        int jaEmRota = sessaoService.getEncomendaService().contarEmRotaPorEntregador(entregadorLogado.getId());
        int vagasDisponiveis = Math.max(0, entregadorLogado.getCapacidadeMaxima() - jaEmRota);

        for (Map.Entry<String, List<Encomenda>> entry : ofertasPorEmpresa.entrySet()) {
            String empId = entry.getKey();
            Optional<Empresa> optEmp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            if (optEmp.isEmpty()) {
                continue;
            }
            Empresa emp = optEmp.get();

            List<Encomenda> todasDoLote = entry.getValue();
            int qtdAceitavel = vagasDisponiveis > 0
                    ? Math.min(todasDoLote.size(), vagasDisponiveis)
                    : Math.min(todasDoLote.size(), entregadorLogado.getCapacidadeMaxima());
            List<Encomenda> subLote = new ArrayList<>(todasDoLote.subList(0, qtdAceitavel));

            RotaEntregador previa = sessaoService.getOtimizadorRota().otimizar(
                    emp, entregadorLogado, subLote, clientesPorId, PRECO_COMBUSTIVEL_REF);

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

            Set<String> destinosUnicos = new LinkedHashSet<>();
            for (Encomenda e : subLote) {
                Cliente cli = clientesPorId.get(e.getClienteId());
                if (cli != null) {
                    destinosUnicos.add(cli.getPontoEndereco().getNome() + " (" + cli.getPontoEndereco().getBairro() + ")");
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
                        clientesPorId,
                        Map.of(entregadorLogado.getId(), entregadorLogado));
                mapaRenderer.setRotasVisiveis(List.of(previa));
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
                } catch (IllegalStateException ex) {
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

    private void atualizarCardParadaAtual(List<Encomenda> sequencia, Map<String, Cliente> clientesPorId) {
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
        Cliente cli = clientesPorId.get(paradaAtual.getClienteId());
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

    private void renderizarListaSequencial(List<Encomenda> sequencia, Map<String, Cliente> clientesPorId) {
        boxListaParadas.getChildren().clear();
        for (int i = 0; i < sequencia.size(); i++) {
            Encomenda enc = sequencia.get(i);
            Cliente cli = clientesPorId.get(enc.getClienteId());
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
