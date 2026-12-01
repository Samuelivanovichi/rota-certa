package com.rotacerta.controller;

import com.rotacerta.algorithm.RoteirizadorMultiEntregador.ResultadoRoteirizacao;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import com.rotacerta.view.MapaCanvasRenderer;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.Locale;

// Tela Central de Rotas da empresa: calcula rotas, recalcula se tirar entregador e publica no Rota Certa
public class MapaRotaController {

    @FXML private Label lblPublicadasRotaCerta;
    @FXML private Label lblInfoConfirmadas;
    @FXML private VBox cardMapa;
    @FXML private Label lblZoom;
    @FXML private Button btnZoomMenos;
    @FXML private Button btnZoomMais;
    @FXML private Button btnResetarZoom;
    @FXML private Pane containerMapa;

    @FXML private VBox cardPlanejamento;
    @FXML private TextField txtPrecoCombustivel;
    @FXML private Button btnCalcularRotas;
    @FXML private Button btnDespacharRotas;
    @FXML private Button btnPublicarRotaCerta;

    @FXML private VBox boxAlertaExcedentes;
    @FXML private Label lblAlertaExcedentes;
    @FXML private Button btnPublicarExcedentes;

    @FXML private VBox cardResumoRotas;
    @FXML private Label lblDistanciaTotal;
    @FXML private Label lblCustoTotal;
    @FXML private Label lblEconomiaTotal;
    @FXML private Label lblRotasGeradasCount;

    @FXML private VBox boxSecaoFiltros;
    @FXML private VBox boxFiltrosEntregadores;
    @FXML private VBox boxCardsRotas;

    private SessaoService sessaoService = SessaoService.getInstance();
    private MapaCanvasRenderer mapaRenderer = new MapaCanvasRenderer();

    private Empresa empresaLogada;
    private ResultadoRoteirizacao ultimoPlanejamento;
    private boolean emModoPlanejamento;
    private boolean reconstruindoCheckboxes;

    private ArrayList<Encomenda> escopoRecalculo = new ArrayList<>();
    private ArrayList<Entregador> frotaChecklist = new ArrayList<>();
    private ArrayList<String> entregadoresSelecionadosIds = new ArrayList<>();

    @FXML
    public void initialize() {
        empresaLogada = sessaoService.getEmpresaLogada();
        if (empresaLogada == null) {
            throw new IllegalStateException("Central de Rotas exige perfil EMPRESA.");
        }

        aplicarEstilos();
        mapaRenderer.vincularAoContainer(containerMapa);

        mapaRenderer.zoomProperty().addListener((obs, o, novoZoom) ->
                lblZoom.setText(String.format("Zoom: %.0f%%", novoZoom.doubleValue() * 100.0)));

        atualizarDadosNoMapa();
        carregarRotasEmAndamentoSeExistirem();
    }

    private void aplicarEstilos() {
        EstiloUi.aplicarPainelBranco(cardMapa);
        EstiloUi.aplicarPainelBranco(cardPlanejamento);
        EstiloUi.aplicarPainelBranco(cardResumoRotas);
        EstiloUi.aplicarPainelBranco(boxSecaoFiltros);
        EstiloUi.aplicarPainelAviso(boxAlertaExcedentes);

        EstiloUi.estilizarBadge(lblPublicadasRotaCerta, "#FEF3C7", "#92400E");
        EstiloUi.estilizarBadge(lblInfoConfirmadas, "#DCFCE7", "#166534");
        EstiloUi.estilizarBadge(lblEconomiaTotal, "#DCFCE7", "#166534");

        EstiloUi.aplicarBotaoSecundario(btnZoomMenos);
        EstiloUi.aplicarBotaoSecundario(btnZoomMais);
        EstiloUi.aplicarBotaoSecundario(btnResetarZoom);

        EstiloUi.aplicarBotaoPrimario(btnCalcularRotas);
        EstiloUi.aplicarBotaoVerde(btnDespacharRotas);
        EstiloUi.aplicarBotaoAmbar(btnPublicarRotaCerta);
        EstiloUi.aplicarBotaoAmbar(btnPublicarExcedentes);
    }

    private void atualizarDadosNoMapa() {
        ArrayList<Encomenda> encomendasEmpresa = sessaoService.getEncomendaService().listarPorEmpresa(empresaLogada.getId());
        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();
        ArrayList<Entregador> entregadores = sessaoService.getUsuarioService().listarEntregadores();

        int qtdConfirmadas = 0;
        int qtdPublicadas = 0;
        for (Encomenda enc : encomendasEmpresa) {
            if (enc.getStatus() == StatusEntrega.CONFIRMADA) {
                qtdConfirmadas++;
                if (enc.isPublicadaNoRotaCerta()) {
                    qtdPublicadas++;
                }
            }
        }

        lblInfoConfirmadas.setText(qtdConfirmadas + (qtdConfirmadas == 1
                ? " confirmada"
                : " confirmadas"));
        lblPublicadasRotaCerta.setText(qtdPublicadas + " publicadas no Rota Certa");

        mapaRenderer.configurarDados(
                sessaoService.getGrafoConquista(),
                empresaLogada,
                encomendasEmpresa,
                clientes,
                entregadores);
    }

    private void carregarRotasEmAndamentoSeExistirem() {
        ArrayList<Encomenda> todas = sessaoService.getEncomendaService().listarPorEmpresa(empresaLogada.getId());
        ArrayList<Encomenda> emRota = new ArrayList<>();
        ArrayList<String> idsEntregadoresEmRota = new ArrayList<>();

        for (Encomenda enc : todas) {
            if (enc.getStatus() == StatusEntrega.EM_ROTA && enc.getEntregadorId() != null) {
                emRota.add(enc);
                if (!idsEntregadoresEmRota.contains(enc.getEntregadorId())) {
                    idsEntregadoresEmRota.add(enc.getEntregadorId());
                }
            }
        }

        if (emRota.isEmpty()) {
            return;
        }

        this.emModoPlanejamento = false;
        this.escopoRecalculo.clear();
        this.escopoRecalculo.addAll(emRota);

        double precoLitro = lerPrecoCombustivelSeguro();
        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();
        ArrayList<RotaEntregador> rotasDespachadas = new ArrayList<>();
        ArrayList<String> ativosEmRotaIds = new ArrayList<>();

        for (String entId : idsEntregadoresEmRota) {
            Entregador ent = sessaoService.getUsuarioService().buscarEntregadorPorId(entId);
            if (ent == null) {
                continue;
            }
            ArrayList<Encomenda> doEntregador = new ArrayList<>();
            for (Encomenda enc : emRota) {
                if (entId.equals(enc.getEntregadorId())) {
                    doEntregador.add(enc);
                }
            }
            ordenarEncomendasPorId(doEntregador);
            rotasDespachadas.add(sessaoService.getOtimizadorRota().otimizar(
                    empresaLogada, ent, doEntregador, clientes, precoLitro));
            ativosEmRotaIds.add(ent.getId());
        }

        configurarChecklistFrota(ativosEmRotaIds);

        if (!rotasDespachadas.isEmpty()) {
            ResultadoRoteirizacao resultadoAtual = new ResultadoRoteirizacao(
                    rotasDespachadas, new ArrayList<>(), emRota.size());
            this.ultimoPlanejamento = resultadoAtual;
            exibirRotasCalculadas(resultadoAtual, false);
            lblRotasGeradasCount.setText(rotasDespachadas.size() + " rota(s) em andamento.");
        }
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

    private void configurarChecklistFrota(ArrayList<String> selecionadosIniciais) {
        frotaChecklist.clear();
        entregadoresSelecionadosIds.clear();

        ArrayList<Entregador> vinculadosDisponiveis = sessaoService.getUsuarioService()
                .listarEntregadoresDaEmpresa(empresaLogada.getId());

        for (Entregador ent : vinculadosDisponiveis) {
            if (ent.isDisponivel() && ent.getCapacidadeMaxima() > 0) {
                frotaChecklist.add(ent);
                if (selecionadosIniciais == null || selecionadosIniciais.contains(ent.getId())) {
                    entregadoresSelecionadosIds.add(ent.getId());
                }
            }
        }

        if (selecionadosIniciais != null) {
            for (String idAtivo : selecionadosIniciais) {
                Entregador entAtivo = sessaoService.getUsuarioService().buscarEntregadorPorId(idAtivo);
                if (entAtivo != null && !frotaChecklist.contains(entAtivo)) {
                    frotaChecklist.add(entAtivo);
                    entregadoresSelecionadosIds.add(idAtivo);
                }
            }
        }

        reconstruindoCheckboxes = true;
        try {
            boxFiltrosEntregadores.getChildren().clear();
            boxSecaoFiltros.setVisible(!frotaChecklist.isEmpty());
            boxSecaoFiltros.setManaged(!frotaChecklist.isEmpty());

            for (Entregador ent : frotaChecklist) {
                CheckBox cb = new CheckBox(
                        ent.getNome() + " (" + ent.getVeiculo().getDescricao()
                                + " • Cap. " + ent.getCapacidadeMaxima() + ")");
                cb.setSelected(entregadoresSelecionadosIds.contains(ent.getId()));

                Circle dot = new Circle(6, Color.web(ent.getCorRotaHex()));
                HBox linhaFiltro = new HBox(8, dot, cb);
                linhaFiltro.setAlignment(Pos.CENTER_LEFT);

                cb.selectedProperty().addListener((obs, oldVal, marcado) -> {
                    if (reconstruindoCheckboxes) {
                        return;
                    }
                    if (marcado) {
                        if (!entregadoresSelecionadosIds.contains(ent.getId())) {
                            entregadoresSelecionadosIds.add(ent.getId());
                        }
                    } else {
                        entregadoresSelecionadosIds.remove(ent.getId());
                    }
                    recalcularRotasComFrotaSelecionada();
                });

                boxFiltrosEntregadores.getChildren().add(linhaFiltro);
            }
        } finally {
            reconstruindoCheckboxes = false;
        }
    }

    @FXML
    private void onCalcularRotas() {
        double precoLitro;
        try {
            precoLitro = Double.parseDouble(txtPrecoCombustivel.getText().trim().replace(",", "."));
            if (precoLitro < 0) {
                throw new NumberFormatException("Negativo");
            }
        } catch (NumberFormatException e) {
            MainController.notificar("Informe um preço de combustível válido (ex: 5.89).",
                    MainController.TipoToast.ERRO);
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Combustível",
                    "Informe um preço de combustível válido (ex: 5.89).");
            return;
        }

        ArrayList<Encomenda> todas = sessaoService.getEncomendaService().listarPorEmpresa(empresaLogada.getId());
        ArrayList<Encomenda> confirmadas = new ArrayList<>();
        for (Encomenda enc : todas) {
            if (enc.getStatus() == StatusEntrega.CONFIRMADA && enc.getEntregadorId() == null) {
                confirmadas.add(enc);
            }
        }

        this.emModoPlanejamento = true;
        this.escopoRecalculo.clear();
        this.escopoRecalculo.addAll(confirmadas);

        configurarChecklistFrota(null);

        if (confirmadas.isEmpty()) {
            ResultadoRoteirizacao vazio = new ResultadoRoteirizacao(new ArrayList<>(), new ArrayList<>(), 0);
            this.ultimoPlanejamento = vazio;
            atualizarDadosNoMapa();
            exibirRotasCalculadas(vazio, false);
            lblRotasGeradasCount.setText("Nenhuma encomenda confirmada disponível.");
            MainController.notificar("Nenhuma encomenda CONFIRMADA para roteirizar.",
                    MainController.TipoToast.INFO);
            return;
        }

        ArrayList<Entregador> selecionados = obterEntregadoresSelecionados();
        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();

        ResultadoRoteirizacao resultado = sessaoService.getRoteirizadorMultiEntregador().calcularRotasParaLista(
                empresaLogada, escopoRecalculo, selecionados, clientes, precoLitro);

        this.ultimoPlanejamento = resultado;
        atualizarDadosNoMapa();
        exibirRotasCalculadas(resultado, !resultado.getRotas().isEmpty());

        if (resultado.getRotas().isEmpty()) {
            lblRotasGeradasCount.setText("Nenhum entregador disponível na frota vinculada.");
            MainController.notificar(
                    "Nenhum entregador disponível na frota. Vincule na aba Frota ou publique no Rota Certa.",
                    MainController.TipoToast.INFO);
            return;
        }

        lblRotasGeradasCount.setText(resultado.getRotas().size() + " rota(s) otimizada(s) para sua frota.");
        MainController.notificar(
                "Rotas calculadas! Economia de " + String.format("%.2f km (%.1f%%)",
                        resultado.getEconomiaTotalKm(), resultado.getEconomiaTotalPercentual()) + ".",
                MainController.TipoToast.SUCESSO);
    }

    private void recalcularRotasComFrotaSelecionada() {
        if (escopoRecalculo.isEmpty()) {
            return;
        }
        double precoLitro = lerPrecoCombustivelSeguro();
        ArrayList<Entregador> selecionados = obterEntregadoresSelecionados();
        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();

        // Quando tirar um entregador, os entregadores restantes cobrem todas as entregas
        boolean cobrirTodas = !selecionados.isEmpty();
        ResultadoRoteirizacao resultado = sessaoService.getRoteirizadorMultiEntregador().calcularRotasParaLista(
                empresaLogada, escopoRecalculo, selecionados, clientes, precoLitro, cobrirTodas);

        if (!emModoPlanejamento) {
            sessaoService.getEncomendaService().reatribuirRotasEmAndamento(
                    resultado.getRotas(), resultado.getEncomendasExcedentes());
        }

        this.ultimoPlanejamento = resultado;
        atualizarDadosNoMapa();
        exibirRotasCalculadas(resultado, emModoPlanejamento && !resultado.getRotas().isEmpty());

        if (resultado.getRotas().isEmpty()) {
            lblRotasGeradasCount.setText("Todos os entregadores foram removidos da entrega atual.");
            MainController.notificar(
                    "Nenhum entregador selecionado. Todas as " + resultado.getEncomendasExcedentes().size()
                            + " entregas ficaram disponíveis como excedentes.",
                    MainController.TipoToast.INFO);
        } else {
            int alocadas = resultado.getTotalConfirmadasConsideradas() - resultado.getEncomendasExcedentes().size();
            lblRotasGeradasCount.setText(
                    resultado.getRotas().size() + " rota(s) recalculada(s) cobrindo " + alocadas + " entrega(s).");
            MainController.notificar(
                    "Rotas recalculadas entre os " + resultado.getRotas().size()
                            + " entregadores restantes (" + alocadas + " entregas alocadas).",
                    MainController.TipoToast.SUCESSO);
        }
    }

    private ArrayList<Entregador> obterEntregadoresSelecionados() {
        ArrayList<Entregador> ativos = new ArrayList<>();
        for (Entregador ent : frotaChecklist) {
            if (entregadoresSelecionadosIds.contains(ent.getId())) {
                ativos.add(ent);
            }
        }
        return ativos;
    }

    @FXML
    private void onDespacharRotas() {
        if (ultimoPlanejamento == null || ultimoPlanejamento.getRotas().isEmpty()) {
            MainController.notificar("Calcule as rotas antes de despachar.", MainController.TipoToast.ERRO);
            return;
        }

        int despachadas = sessaoService.getEncomendaService().despacharRotas(ultimoPlanejamento.getRotas());
        btnDespacharRotas.setDisable(true);
        emModoPlanejamento = false;

        escopoRecalculo.clear();
        for (RotaEntregador r : ultimoPlanejamento.getRotas()) {
            escopoRecalculo.addAll(r.getEncomendasOrdenadas());
        }

        atualizarDadosNoMapa();
        lblRotasGeradasCount.setText(ultimoPlanejamento.getRotas().size() + " rota(s) despachada(s) em andamento.");
        MainController.notificar(
                despachadas + " encomenda(s) despachada(s) para a frota da loja.",
                MainController.TipoToast.SUCESSO);
    }

    @FXML
    private void onPublicarNoRotaCerta() {
        ArrayList<Encomenda> todas = sessaoService.getEncomendaService().listarPorEmpresa(empresaLogada.getId());
        ArrayList<Encomenda> confirmadasSemEntregador = new ArrayList<>();
        int qtdAguardando = 0;
        int qtdEmRota = 0;

        for (Encomenda enc : todas) {
            if (enc.getStatus() == StatusEntrega.CONFIRMADA && enc.getEntregadorId() == null) {
                confirmadasSemEntregador.add(enc);
            } else if (enc.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO) {
                qtdAguardando++;
            } else if (enc.getStatus() == StatusEntrega.EM_ROTA) {
                qtdEmRota++;
            }
        }

        if (confirmadasSemEntregador.isEmpty()) {
            String msg = "Não há encomendas CONFIRMADAS pendentes para publicar no Rota Certa.\n\n"
                    + "Resumo da loja:\n"
                    + "• Aguardando confirmação do cliente: " + qtdAguardando + "\n"
                    + "• Já em rota com entregadores: " + qtdEmRota;
            MainController.notificar("Nenhuma encomenda confirmada disponível para publicar.",
                    MainController.TipoToast.INFO);
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Publicar no Rota Certa", msg);
            return;
        }

        int publicadas = sessaoService.getEncomendaService().publicarNoRotaCerta(confirmadasSemEntregador);
        atualizarDadosNoMapa();
        if (ultimoPlanejamento != null) {
            atualizarCaixaExcedentes(ultimoPlanejamento.getEncomendasExcedentes());
        }

        if (publicadas == 0) {
            String msg = "Todas as " + confirmadasSemEntregador.size()
                    + " encomenda(s) confirmada(s) sem entregador já estão publicadas no mural do Rota Certa "
                    + "para entregadores sem vínculo aceitarem.";
            MainController.notificar("Essas entregas já estão publicadas no Rota Certa.",
                    MainController.TipoToast.INFO);
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Rota Certa", msg);
        } else {
            String msg = publicadas + " entrega(s) publicada(s) no Rota Certa!\n"
                    + "Os entregadores não cadastrados nesta loja já podem visualizar a rota e aceitar na aba 'Entregas Rota Certa'.";
            MainController.notificar(
                    publicadas + " entrega(s) publicada(s) no Rota Certa para entregadores sem vínculo.",
                    MainController.TipoToast.SUCESSO);
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Publicado no Rota Certa", msg);
        }
    }

    @FXML
    private void onPublicarExcedentesNoRotaCerta() {
        if (ultimoPlanejamento == null || ultimoPlanejamento.getEncomendasExcedentes().isEmpty()) {
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Excedentes",
                    "Não há encomendas excedentes no planejamento atual.");
            return;
        }

        ArrayList<Encomenda> excedentes = ultimoPlanejamento.getEncomendasExcedentes();
        int publicadas = sessaoService.getEncomendaService().publicarNoRotaCerta(excedentes);

        atualizarDadosNoMapa();
        atualizarCaixaExcedentes(excedentes);

        StringBuilder codigos = new StringBuilder();
        for (int i = 0; i < excedentes.size(); i++) {
            if (i > 0) {
                codigos.append(", ");
            }
            codigos.append(excedentes.get(i).getCodigoEntrega());
        }

        if (publicadas > 0) {
            MainController.notificar(
                    publicadas + " entrega(s) excedente(s) publicada(s) no Rota Certa.",
                    MainController.TipoToast.SUCESSO);
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Excedentes Publicados",
                    publicadas + " entrega(s) excedente(s) publicada(s) no Rota Certa:\n" + codigos
                            + "\n\nEntregadores não vinculados já podem aceitar pela aba 'Entregas Rota Certa'.");
        } else {
            MainController.notificar(
                    "As entregas excedentes já foram publicadas no Rota Certa.",
                    MainController.TipoToast.INFO);
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Excedentes Publicados",
                    "Todas as entregas excedentes (" + codigos + ") já estão publicadas no Rota Certa.");
        }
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

    private void exibirRotasCalculadas(ResultadoRoteirizacao resultado, boolean permitirDespacho) {
        ArrayList<RotaEntregador> rotas = resultado.getRotas();
        ArrayList<Encomenda> excedentes = resultado.getEncomendasExcedentes();

        this.btnDespacharRotas.setDisable(!permitirDespacho || rotas.isEmpty());

        atualizarCaixaExcedentes(excedentes);

        double distTotal = resultado.getDistanciaTotalFrotaKm();
        double custoTotal = resultado.getCustoTotalCombustivel();
        double econKm = resultado.getEconomiaTotalKm();
        double econPct = resultado.getEconomiaTotalPercentual();

        lblDistanciaTotal.setText(String.format("%.2f km", distTotal));
        lblCustoTotal.setText(String.format("R$ %.2f", custoTotal));
        lblEconomiaTotal.setText(rotas.isEmpty()
                ? "Economia obtida: —"
                : String.format("Economia obtida: -%.2f km (%.1f%%)", econKm, econPct));

        mapaRenderer.setRotasVisiveis(rotas);
        renderizarCardsRotas(rotas);
    }

    private void atualizarCaixaExcedentes(ArrayList<Encomenda> excedentes) {
        if (excedentes == null || excedentes.isEmpty()) {
            boxAlertaExcedentes.setVisible(false);
            boxAlertaExcedentes.setManaged(false);
            return;
        }

        int aindaNaoPublicadas = 0;
        StringBuilder codigos = new StringBuilder();
        for (int i = 0; i < excedentes.size(); i++) {
            Encomenda enc = excedentes.get(i);
            Encomenda atualizada = sessaoService.getEncomendaService().buscarPorId(enc.getId());
            Encomenda real = atualizada != null ? atualizada : enc;
            if (real.getStatus() == StatusEntrega.CONFIRMADA
                    && real.getEntregadorId() == null
                    && !real.isPublicadaNoRotaCerta()) {
                aindaNaoPublicadas++;
            }
            if (i > 0) {
                codigos.append(", ");
            }
            codigos.append(real.getCodigoEntrega());
        }

        boxAlertaExcedentes.setVisible(true);
        boxAlertaExcedentes.setManaged(true);

        if (aindaNaoPublicadas > 0) {
            lblAlertaExcedentes.setText(excedentes.size()
                    + " encomenda(s) excederam a capacidade da frota selecionada: " + codigos);
            btnPublicarExcedentes.setDisable(false);
            btnPublicarExcedentes.setText("Publicar Excedentes no Rota Certa");
        } else {
            lblAlertaExcedentes.setText(excedentes.size()
                    + " excedente(s) já publicada(s) no Rota Certa (" + codigos
                    + "). Aguardando entregadores externos.");
            btnPublicarExcedentes.setDisable(true);
            btnPublicarExcedentes.setText("Excedentes Publicados ✓");
        }
    }

    private void renderizarCardsRotas(ArrayList<RotaEntregador> rotas) {
        boxCardsRotas.getChildren().clear();

        for (RotaEntregador rota : rotas) {
            Entregador ent = rota.getEntregador();
            VBox card = new VBox(8);
            card.setPadding(new Insets(12));
            EstiloUi.aplicarPainelComFaixaLateral(card, ent.getCorRotaHex());

            Circle dot = new Circle(7, Color.web(ent.getCorRotaHex()));
            Label lblTitulo = new Label(ent.getNome());
            lblTitulo.setFont(Font.font("System", FontWeight.BOLD, 13.5));
            lblTitulo.setTextFill(Color.web("#111827"));

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            int qtdParadas = rota.getEncomendasOrdenadas().size();
            String textoParadas = qtdParadas > ent.getCapacidadeMaxima()
                    ? qtdParadas + " paradas (extra)"
                    : qtdParadas + "/" + ent.getCapacidadeMaxima() + " paradas";
            Label lblParadas = EstiloUi.criarBadge(textoParadas, "#DBEAFE", "#1E40AF");
            HBox topo = new HBox(8, dot, lblTitulo, spacer, lblParadas);
            topo.setAlignment(Pos.CENTER_LEFT);

            String consumoInfo = ent.getConsumoKmPorLitro() <= 0
                    ? "0 km/L"
                    : String.format(Locale.ROOT, "%.1f km/L", ent.getConsumoKmPorLitro());
            Label lblMetricas = new Label(String.format(
                    "%s (%s) • %.2f km • %.0f min • R$ %.2f • Econ. %.1f%%",
                    ent.getVeiculo().getDescricao(),
                    consumoInfo,
                    rota.getDistanciaTotalKm(),
                    rota.getTempoEstimadoMin(),
                    rota.getCustoCombustivel(),
                    rota.getEconomiaPercentual()));
            lblMetricas.setFont(Font.font("System", FontWeight.BOLD, 11.5));
            lblMetricas.setTextFill(Color.web("#1F2937"));
            lblMetricas.setWrapText(true);

            VBox listaParadas = new VBox(3);
            ArrayList<Encomenda> paradas = rota.getEncomendasOrdenadas();
            for (int i = 0; i < paradas.size(); i++) {
                Encomenda enc = paradas.get(i);
                Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(enc.getClienteId());
                String pontoStr = cli != null ? cli.getPontoEndereco().toString() : "—";
                String nomeCli = cli != null ? cli.getNome() : "Cliente";
                Label item = new Label((i + 1) + ". [" + enc.getCodigoEntrega() + "] " + nomeCli + " — " + pontoStr);
                item.setTextFill(Color.web("#4B5563"));
                item.setFont(Font.font("System", 11.5));
                item.setWrapText(true);
                listaParadas.getChildren().add(item);
            }

            card.getChildren().addAll(topo, lblMetricas, new Separator(), listaParadas);
            boxCardsRotas.getChildren().add(card);
        }
    }

    private double lerPrecoCombustivelSeguro() {
        try {
            return Double.parseDouble(txtPrecoCombustivel.getText().trim().replace(",", "."));
        } catch (Exception e) {
            return 5.89;
        }
    }
}
