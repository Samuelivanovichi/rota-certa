package com.rotacerta.controller;

import com.rotacerta.exception.EntregaNaoConfirmadaException;
import com.rotacerta.exception.EntregadorIndisponivelException;
import com.rotacerta.model.BairroConquista;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TurnoEntrega;
import com.rotacerta.service.EncomendaService.ResumoEconomia;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;

// Tela de Expedicao e Economia: agrupa entregas por bairro/turno e bloqueia despacho sem confirmacao
public class ExpedicaoController {

    private static final String FILTRO_TODOS_TURNOS = "Todos os Turnos";

    @FXML private TextField txtCustoViagem;
    @FXML private Button btnRecalcularIndicadores;

    @FXML private VBox cardMetricConfirmadas;
    @FXML private Label lblQtdConfirmadas;
    @FXML private Label lblQtdPendentes;

    @FXML private VBox cardMetricEvitadas;
    @FXML private Label lblViagensEvitadas;
    @FXML private Label lblKmEvitados;

    @FXML private VBox cardMetricEconomia;
    @FXML private Label lblEconomiaReais;

    @FXML private VBox cardMetricSucesso;
    @FXML private Label lblTaxaSucesso;
    @FXML private Label lblTentativasFrustradas;

    @FXML private VBox cardControlesExpedicao;
    @FXML private ComboBox<String> cmbFiltroTurnoExpedicao;
    @FXML private CheckBox chkMostrarPendentes;
    @FXML private Label lblResumoSelecao;
    @FXML private ComboBox<Entregador> cmbEntregadorDespacho;
    @FXML private Button btnDespacharSelecionadas;
    @FXML private Button btnPublicarRotaCerta;
    @FXML private VBox boxListaPorBairro;

    private SessaoService sessaoService = SessaoService.getInstance();
    private Empresa empresaLogada;
    private ArrayList<Encomenda> encomendasSelecionadas = new ArrayList<>();

    @FXML
    public void initialize() {
        empresaLogada = sessaoService.getEmpresaLogada();
        if (empresaLogada == null) {
            throw new IllegalStateException("Tela de expedição exige perfil EMPRESA.");
        }

        aplicarEstilos();
        configurarFiltrosECombo();
        atualizarTelaCompleta();
    }

    private void aplicarEstilos() {
        EstiloUi.aplicarPainelBranco(cardMetricConfirmadas);
        EstiloUi.aplicarPainelBranco(cardMetricEvitadas);
        EstiloUi.aplicarPainelBranco(cardMetricEconomia);
        EstiloUi.aplicarPainelBranco(cardMetricSucesso);
        EstiloUi.aplicarPainelBranco(cardControlesExpedicao);

        EstiloUi.aplicarBotaoSecundario(btnRecalcularIndicadores);
        EstiloUi.aplicarBotaoVerde(btnDespacharSelecionadas);
        EstiloUi.aplicarBotaoAmbar(btnPublicarRotaCerta);
    }

    private void configurarFiltrosECombo() {
        cmbFiltroTurnoExpedicao.getItems().add(FILTRO_TODOS_TURNOS);
        for (TurnoEntrega t : TurnoEntrega.values()) {
            cmbFiltroTurnoExpedicao.getItems().add(t.getDescricao());
        }
        cmbFiltroTurnoExpedicao.setValue(FILTRO_TODOS_TURNOS);
        cmbFiltroTurnoExpedicao.valueProperty().addListener((obs, o, n) -> renderizarListaPorBairro());
        chkMostrarPendentes.selectedProperty().addListener((obs, o, n) -> renderizarListaPorBairro());

        cmbEntregadorDespacho.setCellFactory(lv -> criarCelulaEntregador());
        cmbEntregadorDespacho.setButtonCell(criarCelulaEntregador());
    }

    private ListCell<Entregador> criarCelulaEntregador() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Entregador ent, boolean empty) {
                super.updateItem(ent, empty);
                if (empty || ent == null) {
                    setText(null);
                } else {
                    int emRota = sessaoService.getEncomendaService().contarEmRotaPorEntregador(ent.getId());
                    String status = ent.isDisponivel() ? "Disp." : "Indisp.";
                    setText(ent.getNome() + " (" + ent.getVeiculo().getDescricao()
                            + " • " + emRota + "/" + ent.getCapacidadeMaxima() + " • " + status + ")");
                }
            }
        };
    }

    @FXML
    private void onAtualizarTela() {
        atualizarTelaCompleta();
    }

    private void atualizarTelaCompleta() {
        atualizarIndicadores();
        atualizarComboEntregadores();
        renderizarListaPorBairro();
    }

    private void atualizarIndicadores() {
        double custoViagem = lerCustoViagemSeguro();
        ArrayList<Cliente> clientes = sessaoService.getUsuarioService().listarClientes();
        ResumoEconomia resumo = sessaoService.getEncomendaService()
                .calcularResumoEmpresa(empresaLogada.getId(), custoViagem, clientes);

        lblQtdConfirmadas.setText(String.valueOf(resumo.confirmadas));
        lblQtdPendentes.setText(resumo.aguardando + " aguardando • " + resumo.reagendadas + " reagendadas");
        lblViagensEvitadas.setText(String.valueOf(resumo.viagensEvitadas));
        lblKmEvitados.setText(String.format("~%.1f km não rodados à toa", resumo.kmEvitados));
        lblEconomiaReais.setText(String.format("R$ %.2f", resumo.economiaEstimadaReais));
        lblTaxaSucesso.setText(String.format("%.0f%%", resumo.taxaSucessoPercentual));
        lblTentativasFrustradas.setText(resumo.tentativasFrustradas
                + (resumo.tentativasFrustradas == 1 ? " tentativa frustrada" : " tentativas frustradas"));
    }

    private void atualizarComboEntregadores() {
        Entregador anterior = cmbEntregadorDespacho.getValue();
        ArrayList<Entregador> frota = sessaoService.getUsuarioService()
                .listarEntregadoresDaEmpresa(empresaLogada.getId());
        cmbEntregadorDespacho.getItems().setAll(frota);
        if (anterior != null && frota.contains(anterior)) {
            cmbEntregadorDespacho.setValue(anterior);
        } else if (!frota.isEmpty()) {
            cmbEntregadorDespacho.setValue(frota.get(0));
        } else {
            cmbEntregadorDespacho.setValue(null);
        }
    }

    private void renderizarListaPorBairro() {
        boxListaPorBairro.getChildren().clear();
        encomendasSelecionadas.clear();

        String filtroTurno = cmbFiltroTurnoExpedicao.getValue();
        boolean mostrarPendentes = chkMostrarPendentes.isSelected();

        ArrayList<Encomenda> todas = sessaoService.getEncomendaService().listarPorEmpresa(empresaLogada.getId());
        ArrayList<Encomenda> visiveis = new ArrayList<>();

        for (Encomenda enc : todas) {
            if (enc.getStatus() == StatusEntrega.EM_ROTA || enc.getStatus() == StatusEntrega.ENTREGUE) {
                continue;
            }
            if (!mostrarPendentes && enc.getStatus() != StatusEntrega.CONFIRMADA) {
                continue;
            }
            if (filtroTurno != null && !FILTRO_TODOS_TURNOS.equals(filtroTurno)
                    && !enc.getTurno().getDescricao().equals(filtroTurno)) {
                continue;
            }
            visiveis.add(enc);
        }

        if (visiveis.isEmpty()) {
            VBox vazio = new VBox(8);
            vazio.setPadding(new Insets(14));
            EstiloUi.aplicarPainelBranco(vazio);
            Label lbl = new Label("Nenhuma encomenda pendente de expedição para este filtro.");
            lbl.setTextFill(Color.web("#4B5563"));
            lbl.setFont(Font.font("System", 12.5));
            vazio.getChildren().add(lbl);
            boxListaPorBairro.getChildren().add(vazio);
            atualizarResumoSelecao();
            return;
        }

        // Agrupa os pedidos pelos bairros de Vitoria da Conquista
        ArrayList<BairroConquista> bairrosPresentes = new ArrayList<>();
        for (Encomenda enc : visiveis) {
            Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(enc.getClienteId());
            if (cli != null && !bairrosPresentes.contains(cli.getBairro())) {
                bairrosPresentes.add(cli.getBairro());
            }
        }
        ordenarBairrosPorNome(bairrosPresentes);

        for (BairroConquista bairro : bairrosPresentes) {
            ArrayList<Encomenda> doBairro = new ArrayList<>();
            for (Encomenda enc : visiveis) {
                Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(enc.getClienteId());
                if (cli != null && cli.getBairro() == bairro) {
                    doBairro.add(enc);
                }
            }
            boxListaPorBairro.getChildren().add(criarCardGrupoBairro(bairro, doBairro));
        }

        atualizarResumoSelecao();
    }

    private void ordenarBairrosPorNome(ArrayList<BairroConquista> lista) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).getNome().compareTo(lista.get(j).getNome()) > 0) {
                    BairroConquista aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }
    }

    private VBox criarCardGrupoBairro(BairroConquista bairro, ArrayList<Encomenda> lista) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(12));
        EstiloUi.aplicarPainelComFaixaLateral(card, EstiloUi.COR_NAVY);

        Label lblBairro = new Label(bairro.getNome() + " — CEP base " + bairro.getCepBase());
        lblBairro.setFont(Font.font("System", FontWeight.BOLD, 14));
        lblBairro.setTextFill(Color.web("#111827"));

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        Label lblQtd = EstiloUi.criarBadge(
                lista.size() + (lista.size() == 1 ? " pedido" : " pedidos"), "#DBEAFE", "#1E40AF");
        HBox topo = new HBox(10, lblBairro, espaco, lblQtd);
        topo.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(topo, new Separator());

        for (Encomenda enc : lista) {
            Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(enc.getClienteId());
            String nomeCli = cli != null ? cli.getNome() : "Cliente";
            String endCli = cli != null ? cli.getEndereco() : "—";

            CheckBox cb = new CheckBox();
            // Ja deixa marcadas as confirmadas que ainda nao foram publicadas
            if (enc.getStatus() == StatusEntrega.CONFIRMADA && !enc.isPublicadaNoRotaCerta()) {
                cb.setSelected(true);
                encomendasSelecionadas.add(enc);
            }
            cb.selectedProperty().addListener((obs, oldVal, marcado) -> {
                if (marcado) {
                    if (!encomendasSelecionadas.contains(enc)) {
                        encomendasSelecionadas.add(enc);
                    }
                } else {
                    encomendasSelecionadas.remove(enc);
                }
                atualizarResumoSelecao();
            });

            Label lblLinha1 = new Label("[" + enc.getCodigoEntrega() + "] " + enc.getNome() + " — " + nomeCli);
            lblLinha1.setFont(Font.font("System", FontWeight.BOLD, 12.5));
            lblLinha1.setTextFill(Color.web("#1F2937"));

            String obsTxt = enc.getObservacaoRecebimento().isBlank()
                    ? ""
                    : " • Obs: " + enc.getObservacaoRecebimento();
            String pubTxt = enc.isPublicadaNoRotaCerta() ? " • [Publicada no Rota Certa]" : "";
            Label lblLinha2 = new Label(endCli + " • " + enc.getAgendamentoResumo() + obsTxt + pubTxt);
            lblLinha2.setFont(Font.font("System", 11.5));
            lblLinha2.setTextFill(Color.web("#4B5563"));
            lblLinha2.setWrapText(true);

            VBox info = new VBox(2, lblLinha1, lblLinha2);
            HBox.setHgrow(info, Priority.ALWAYS);

            Label badge = EstiloUi.criarBadgeStatus(enc.getStatus());

            Button btnHist = new Button("Histórico");
            EstiloUi.aplicarBotaoSecundario(btnHist);
            btnHist.setPadding(new Insets(4, 8, 4, 8));
            btnHist.setOnAction(e -> EstiloUi.mostrarHistorico(enc));

            HBox linha = new HBox(10, cb, info, badge, btnHist);
            linha.setAlignment(Pos.CENTER_LEFT);
            linha.setPadding(new Insets(7));
            String fundoLinha = enc.getStatus() == StatusEntrega.CONFIRMADA ? "#F0FDF4" : "#F8FAFC";
            EstiloUi.aplicarFundo(linha, fundoLinha, 4);
            EstiloUi.aplicarBorda(linha, "#E2E8F0", 4, 1);

            card.getChildren().add(linha);
        }

        return card;
    }

    private void atualizarResumoSelecao() {
        lblResumoSelecao.setText(encomendasSelecionadas.size()
                + (encomendasSelecionadas.size() == 1 ? " selecionada" : " selecionadas"));
    }

    @FXML
    private void onDespacharSelecionadas() {
        if (encomendasSelecionadas.isEmpty()) {
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Expedição",
                    "Marque pelo menos uma encomenda na lista para despachar.");
            return;
        }
        Entregador entregador = cmbEntregadorDespacho.getValue();
        try {
            int qtd = sessaoService.getEncomendaService()
                    .despacharParaEntregador(encomendasSelecionadas, entregador);
            atualizarTelaCompleta();
            MainController.notificar(
                    qtd + " entrega(s) confirmada(s) despachada(s) para " + entregador.getNome() + "!",
                    MainController.TipoToast.SUCESSO);
        } catch (EntregaNaoConfirmadaException ex) {
            MainController.notificar("Despacho bloqueado: existe encomenda sem confirmação do cliente.",
                    MainController.TipoToast.ERRO);
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Despacho Bloqueado (Sem Confirmação)", ex.getMessage());
        } catch (EntregadorIndisponivelException | IllegalArgumentException | IllegalStateException ex) {
            MainController.notificar(ex.getMessage(), MainController.TipoToast.ERRO);
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Entregador Indisponível", ex.getMessage());
        }
    }

    @FXML
    private void onPublicarNoRotaCerta() {
        if (encomendasSelecionadas.isEmpty()) {
            EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Rota Certa",
                    "Marque pelo menos uma encomenda confirmada para publicar aos entregadores autônomos.");
            return;
        }
        try {
            int qtd = sessaoService.getEncomendaService().publicarNoRotaCerta(encomendasSelecionadas);
            atualizarTelaCompleta();
            if (qtd > 0) {
                MainController.notificar(
                        qtd + " entrega(s) publicada(s) no Rota Certa para entregadores autônomos!",
                        MainController.TipoToast.SUCESSO);
                EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Publicado no Rota Certa",
                        qtd + " entrega(s) publicada(s)! Entregadores sem vínculo fixo já podem aceitar na aba 'Entregas Abertas'.");
            } else {
                EstiloUi.mostrarAlerta(Alert.AlertType.INFORMATION, "Rota Certa",
                        "As encomendas confirmadas selecionadas já estão publicadas no mural.");
            }
        } catch (EntregaNaoConfirmadaException ex) {
            MainController.notificar("Publicação bloqueada: confirme a presença do cliente primeiro.",
                    MainController.TipoToast.ERRO);
            EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Publicação Bloqueada", ex.getMessage());
        }
    }

    private double lerCustoViagemSeguro() {
        try {
            double val = Double.parseDouble(txtCustoViagem.getText().trim().replace(",", "."));
            return Math.max(0.0, val);
        } catch (Exception e) {
            return 8.50;
        }
    }
}
