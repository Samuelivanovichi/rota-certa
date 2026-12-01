package com.rotacerta.controller;

import com.rotacerta.exception.EntregadorIndisponivelException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.service.EncomendaService.OfertaLoja;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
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
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;

// Tela do entregador: lista de entregas por turno/bairro, validacao de codigo e ofertas abertas
public class EntregadorController {

    @FXML private Label lblTituloEntregador;
    @FXML private Label lblCodigoVinculoEntregador;
    @FXML private Button btnCopiarCodigoEntregador;
    @FXML private Label lblInfoFrotaEntregador;
    @FXML private ToggleButton tglDisponivel;

    @FXML private TabPane tabPaneEntregador;
    @FXML private Tab tabMinhasEntregas;
    @FXML private Tab tabMuralRotaCerta;

    @FXML private VBox cardProgresso;
    @FXML private Label lblProgressoTexto;
    @FXML private ProgressBar progressEntregas;
    @FXML private VBox boxListaEntregasEntregador;

    @FXML private Button btnAtualizarMural;
    @FXML private VBox boxOfertasRotaCerta;

    private SessaoService sessaoService = SessaoService.getInstance();
    private Entregador entregadorLogado;

    @FXML
    public void initialize() {
        entregadorLogado = sessaoService.getEntregadorLogado();
        if (entregadorLogado == null) {
            throw new IllegalStateException("Tela do entregador exige perfil ENTREGADOR.");
        }

        EstiloUi.aplicarPainelBranco(cardProgresso);
        EstiloUi.estilizarPillCodigo(lblCodigoVinculoEntregador);
        EstiloUi.aplicarBotaoSecundario(btnCopiarCodigoEntregador);
        EstiloUi.aplicarBotaoSecundario(btnAtualizarMural);

        lblTituloEntregador.setText(entregadorLogado.getNome());
        lblCodigoVinculoEntregador.setText(entregadorLogado.getCodigoVinculo());

        atualizarResumoFrota();
        atualizarToggleDisponibilidade();
        renderizarMinhasEntregas();
        renderizarMuralRotaCerta();
    }

    private void atualizarResumoFrota() {
        StringBuilder empresasStr = new StringBuilder();
        for (String empId : entregadorLogado.getEmpresasVinculadasIds()) {
            if (empresasStr.length() > 0) {
                empresasStr.append(", ");
            }
            Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            empresasStr.append(emp != null ? emp.getNome() : empId);
        }

        String vinculoTexto = empresasStr.length() == 0
                ? "Entregador Autônomo (sem vínculo fixo)"
                : "Lojas vinculadas: " + empresasStr;

        String consumoTxt = entregadorLogado.getVeiculo() == TipoVeiculo.BICICLETA
                ? "0 km/L"
                : String.format(Locale.ROOT, "%.1f km/L", entregadorLogado.getConsumoKmPorLitro());

        lblInfoFrotaEntregador.setText(
                entregadorLogado.getVeiculo().getDescricao() + " (" + consumoTxt + ")"
                        + " • Cap. " + entregadorLogado.getCapacidadeMaxima() + " entregas"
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
        MainController.notificar("Código " + entregadorLogado.getCodigoVinculo() + " copiado!",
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
        MainController.notificar("Ofertas do Rota Certa atualizadas.", MainController.TipoToast.INFO);
    }

    private void renderizarMinhasEntregas() {
        ArrayList<Encomenda> todas = sessaoService.getEncomendaService().listarPorEntregador(entregadorLogado.getId());
        ArrayList<Encomenda> ativasEConcluidas = new ArrayList<>();
        int concluidas = 0;

        for (Encomenda e : todas) {
            if (e.getStatus() == StatusEntrega.EM_ROTA || e.getStatus() == StatusEntrega.ENTREGUE) {
                ativasEConcluidas.add(e);
                if (e.getStatus() == StatusEntrega.ENTREGUE) {
                    concluidas++;
                }
            }
        }

        // Coloca primeiro as que ainda estao Em Rota e ordena por turno e bairro
        ordenarEntregas(ativasEConcluidas);

        int total = ativasEConcluidas.size();
        double progresso = total == 0 ? 0.0 : (double) concluidas / total;
        progressEntregas.setProgress(progresso);
        lblProgressoTexto.setText(String.format("%d de %d concluídas (%.0f%%)", concluidas, total, progresso * 100.0));
        tabMinhasEntregas.setText("Minhas Entregas (" + (total - concluidas) + " pendentes)");

        boxListaEntregasEntregador.getChildren().clear();
        if (ativasEConcluidas.isEmpty()) {
            VBox vazio = new VBox(8);
            vazio.setPadding(new Insets(14));
            EstiloUi.aplicarPainelBranco(vazio);
            Label lbl = new Label("Você não possui entregas atribuídas no momento. Confira a aba 'Entregas Abertas' ou aguarde despacho da loja.");
            lbl.setTextFill(Color.web("#4B5563"));
            lbl.setFont(Font.font("System", 12.5));
            lbl.setWrapText(true);
            vazio.getChildren().add(lbl);
            boxListaEntregasEntregador.getChildren().add(vazio);
            return;
        }

        for (Encomenda enc : ativasEConcluidas) {
            boxListaEntregasEntregador.getChildren().add(criarCardEntrega(enc));
        }
    }

    private void ordenarEntregas(ArrayList<Encomenda> lista) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (deveVirDepois(lista.get(i), lista.get(j))) {
                    Encomenda aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }
    }

    private boolean deveVirDepois(Encomenda a, Encomenda b) {
        boolean aEntregue = a.getStatus() == StatusEntrega.ENTREGUE;
        boolean bEntregue = b.getStatus() == StatusEntrega.ENTREGUE;
        if (aEntregue != bEntregue) {
            return aEntregue;
        }
        int cmpTurno = Integer.compare(a.getTurno().ordinal(), b.getTurno().ordinal());
        if (cmpTurno != 0) {
            return cmpTurno > 0;
        }
        Cliente ca = sessaoService.getUsuarioService().buscarClientePorId(a.getClienteId());
        Cliente cb = sessaoService.getUsuarioService().buscarClientePorId(b.getClienteId());
        String ba = ca != null ? ca.getBairro().getNome() : "";
        String bb = cb != null ? cb.getBairro().getNome() : "";
        return ba.compareTo(bb) > 0;
    }

    private VBox criarCardEntrega(Encomenda enc) {
        VBox card = new VBox(9);
        card.setPadding(new Insets(13));
        boolean entregue = enc.getStatus() == StatusEntrega.ENTREGUE;
        EstiloUi.aplicarPainelComFaixaLateral(card, entregue ? "#64748B" : EstiloUi.COR_NAVY);

        Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(enc.getEmpresaId());
        Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(enc.getClienteId());

        String nomeLoja = emp != null ? emp.getNome() : "Loja";
        String nomeCli = cli != null ? cli.getNome() : "Cliente";
        String enderecoCli = cli != null ? cli.getEnderecoCompleto() : "Vitória da Conquista";
        String telCli = cli != null ? cli.getTelefone() : "—";

        Label lblTitulo = new Label(enc.getNome() + " — " + nomeCli);
        lblTitulo.setFont(Font.font("System", FontWeight.BOLD, 14));
        lblTitulo.setTextFill(Color.web("#111827"));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnHist = new Button("Histórico");
        EstiloUi.aplicarBotaoSecundario(btnHist);
        btnHist.setOnAction(e -> EstiloUi.mostrarHistorico(enc));

        Label badge = EstiloUi.criarBadgeStatus(enc.getStatus());

        HBox topo = new HBox(8, lblTitulo, spacer, btnHist, badge);
        topo.setAlignment(Pos.CENTER_LEFT);

        Label lblDetalhes = new Label(
                "Retirada: " + nomeLoja + " • Horário confirmado: " + enc.getAgendamentoResumo()
                        + "\nDestino: " + enderecoCli + " • Tel: " + telCli);
        lblDetalhes.setTextFill(Color.web("#374151"));
        lblDetalhes.setFont(Font.font("System", 12));
        lblDetalhes.setWrapText(true);

        card.getChildren().addAll(topo, lblDetalhes);

        if (!enc.getObservacaoRecebimento().isBlank()) {
            Label lblObs = new Label("Observação do destinatário: " + enc.getObservacaoRecebimento());
            lblObs.setFont(Font.font("System", FontWeight.BOLD, 12));
            lblObs.setTextFill(Color.web("#92400E"));
            lblObs.setWrapText(true);
            card.getChildren().add(lblObs);
        }

        if (!entregue) {
            TextField txtCodigo = new TextField();
            txtCodigo.setPromptText("Código do cliente (RC-XXXX)");
            txtCodigo.setPrefWidth(210);

            Button btnConcluir = new Button("Validar Código e Concluir");
            EstiloUi.aplicarBotaoVerde(btnConcluir);
            btnConcluir.setOnAction(e -> {
                boolean ok = sessaoService.getEncomendaService()
                        .validarEConcluirEntrega(enc.getId(), txtCodigo.getText(), entregadorLogado.getNome());
                if (ok) {
                    renderizarMinhasEntregas();
                    MainController.notificar("Entrega " + enc.getCodigoEntrega() + " concluída com sucesso!",
                            MainController.TipoToast.SUCESSO);
                } else {
                    EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Código Inválido",
                            "O código informado não confere com o código RC-XXXX do cliente.");
                }
            });

            Button btnAusente = new Button("Cliente Ausente");
            EstiloUi.aplicarBotaoPerigo(btnAusente);
            btnAusente.setOnAction(e -> {
                TextInputDialog dlg = new TextInputDialog("Ninguém atendeu no endereço");
                dlg.setTitle("Registrar Tentativa Frustrada");
                dlg.setHeaderText("O destinatário não foi encontrado em " + enderecoCli + "?");
                dlg.setContentText("Motivo:");
                Optional<String> motivo = dlg.showAndWait();
                if (motivo.isPresent()) {
                    sessaoService.getEncomendaService().registrarTentativaFrustrada(
                            enc.getId(), entregadorLogado.getNome(), motivo.get());
                    renderizarMinhasEntregas();
                    MainController.notificar("Tentativa frustrada registrada. Pedido liberado para o cliente reagendar.",
                            MainController.TipoToast.INFO);
                }
            });

            Region spAcoes = new Region();
            HBox.setHgrow(spAcoes, Priority.ALWAYS);
            HBox barraAcoes = new HBox(8, txtCodigo, btnConcluir, spAcoes, btnAusente);
            barraAcoes.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().addAll(new Separator(), barraAcoes);
        }

        return card;
    }

    private void renderizarMuralRotaCerta() {
        ArrayList<OfertaLoja> ofertas = sessaoService.getEncomendaService()
                .listarEntregasPublicadasParaEntregador(entregadorLogado);

        tabMuralRotaCerta.setText("Entregas Abertas (" + ofertas.size() + ")");
        boxOfertasRotaCerta.getChildren().clear();

        if (ofertas.isEmpty()) {
            VBox vazio = new VBox(8);
            vazio.setPadding(new Insets(14));
            EstiloUi.aplicarPainelBranco(vazio);
            Label lbl = new Label("Não há novas entregas abertas no Rota Certa para você no momento.");
            lbl.setTextFill(Color.web("#4B5563"));
            lbl.setFont(Font.font("System", 12.5));
            vazio.getChildren().add(lbl);
            boxOfertasRotaCerta.getChildren().add(vazio);
            return;
        }

        int jaEmRota = sessaoService.getEncomendaService().contarEmRotaPorEntregador(entregadorLogado.getId());
        int vagas = Math.max(0, entregadorLogado.getCapacidadeMaxima() - jaEmRota);

        for (OfertaLoja oferta : ofertas) {
            String empId = oferta.getEmpresaId();
            Empresa emp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            if (emp == null) {
                continue;
            }

            ArrayList<Encomenda> lote = oferta.getEncomendas();

            VBox card = new VBox(8);
            card.setPadding(new Insets(12));
            EstiloUi.aplicarPainelComFaixaLateral(card, "#B45309");

            Label lblLoja = new Label(emp.getNome() + " (" + emp.getEnderecoCompleto() + ")");
            lblLoja.setFont(Font.font("System", FontWeight.BOLD, 14));
            lblLoja.setTextFill(Color.web("#111827"));

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);

            Label lblQtd = EstiloUi.criarBadge(
                    lote.size() + (lote.size() == 1 ? " entrega confirmada" : " entregas confirmadas"),
                    "#FEF3C7", "#92400E");

            HBox topo = new HBox(8, lblLoja, sp, lblQtd);
            topo.setAlignment(Pos.CENTER_LEFT);

            ArrayList<String> bairrosUnicos = new ArrayList<>();
            for (Encomenda enc : lote) {
                Cliente cli = sessaoService.getUsuarioService().buscarClientePorId(enc.getClienteId());
                if (cli != null) {
                    String b = cli.getBairro().getNome() + " (" + enc.getTurno().getDescricao() + ")";
                    if (!bairrosUnicos.contains(b)) {
                        bairrosUnicos.add(b);
                    }
                }
            }

            Label lblDest = new Label("Bairros / Turnos confirmados: " + String.join(" • ", bairrosUnicos));
            lblDest.setTextFill(Color.web("#4B5563"));
            lblDest.setFont(Font.font("System", 12));
            lblDest.setWrapText(true);

            Button btnAceitar = new Button(vagas > 0 ? "Aceitar Entregas" : "Capacidade Cheia");
            EstiloUi.aplicarBotaoVerde(btnAceitar);
            btnAceitar.setDisable(vagas <= 0);
            btnAceitar.setOnAction(e -> {
                try {
                    int aceitas = sessaoService.getEncomendaService()
                            .aceitarEntregaPublicada(empId, entregadorLogado, lote);
                    if (aceitas > 0) {
                        renderizarMinhasEntregas();
                        renderizarMuralRotaCerta();
                        tabPaneEntregador.getSelectionModel().select(tabMinhasEntregas);
                        MainController.notificar(
                                aceitas + " entrega(s) de " + emp.getNome() + " adicionada(s) à sua lista!",
                                MainController.TipoToast.SUCESSO);
                    }
                } catch (EntregadorIndisponivelException ex) {
                    MainController.notificar(ex.getMessage(), MainController.TipoToast.ERRO);
                    EstiloUi.mostrarAlerta(Alert.AlertType.WARNING, "Indisponível", ex.getMessage());
                }
            });

            Button btnRecusar = new Button("Recusar");
            EstiloUi.aplicarBotaoPerigo(btnRecusar);
            btnRecusar.setOnAction(e -> {
                sessaoService.getEncomendaService().recusarEntregaPublicada(entregadorLogado.getId(), empId);
                renderizarMuralRotaCerta();
                MainController.notificar("Oferta de " + emp.getNome() + " recusada.", MainController.TipoToast.INFO);
            });

            HBox acoes = new HBox(8, btnAceitar, btnRecusar);
            card.getChildren().addAll(topo, lblDest, new Separator(), acoes);
            boxOfertasRotaCerta.getChildren().add(card);
        }
    }
}
