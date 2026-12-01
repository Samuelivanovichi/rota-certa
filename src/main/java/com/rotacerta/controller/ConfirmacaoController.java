package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.service.SessaoService;
import com.rotacerta.view.EstiloUi;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.List;
import java.util.Optional;

/**
 * Controller da tela do cliente ("Minhas Encomendas").
 * Mostra o código CL-XXXX, as lojas vinculadas e os pedidos do cliente.
 */
public class ConfirmacaoController {

    @FXML private HBox cardCabecalhoCliente;
    @FXML private Label lblNomeCliente;
    @FXML private Label lblEnderecoCliente;
    @FXML private Label lblLojasVinculadas;
    @FXML private Label lblCodigoVinculoCliente;
    @FXML private Button btnCopiarCodigoCliente;
    @FXML private Label lblResumoPedidosCliente;
    @FXML private VBox boxListaEncomendasCliente;

    private final SessaoService sessaoService = SessaoService.getInstance();
    private Cliente clienteLogado;

    @FXML
    public void initialize() {
        clienteLogado = sessaoService.getClienteLogado()
                .orElseThrow(() -> new IllegalStateException("Tela Minhas Encomendas exige perfil CLIENTE."));

        EstiloUi.aplicarPainelBranco(cardCabecalhoCliente);
        EstiloUi.estilizarPillCodigo(lblCodigoVinculoCliente);
        EstiloUi.aplicarBotaoSecundario(btnCopiarCodigoCliente);
        EstiloUi.estilizarBadge(lblResumoPedidosCliente, "#DBEAFE", "#1E40AF");

        lblNomeCliente.setText("Olá, " + clienteLogado.getNome());
        lblEnderecoCliente.setText("Endereço: " + clienteLogado.getPontoEndereco().toString()
                + " • Tel: " + clienteLogado.getTelefone());
        lblCodigoVinculoCliente.setText(clienteLogado.getCodigoVinculo());

        StringBuilder nomesLojas = new StringBuilder();
        for (String empId : clienteLogado.getEmpresasVinculadasIds()) {
            if (nomesLojas.length() > 0) {
                nomesLojas.append(", ");
            }
            Optional<Empresa> optEmp = sessaoService.getUsuarioService().buscarEmpresaPorId(empId);
            nomesLojas.append(optEmp.isPresent() ? optEmp.get().getNome() : empId);
        }

        lblLojasVinculadas.setText(nomesLojas.length() == 0
                ? "Lojas em que está cadastrado: nenhuma ainda (informe o código " + clienteLogado.getCodigoVinculo() + ")"
                : "Lojas em que está cadastrado: " + nomesLojas);

        renderizarEncomendas();
    }

    @FXML
    private void onCopiarCodigoVinculo() {
        ClipboardContent content = new ClipboardContent();
        content.putString(clienteLogado.getCodigoVinculo());
        Clipboard.getSystemClipboard().setContent(content);
        MainController.notificar(
                "Código " + clienteLogado.getCodigoVinculo() + " copiado! Envie à loja onde deseja se cadastrar.",
                MainController.TipoToast.INFO);
    }

    private void renderizarEncomendas() {
        List<Encomenda> minhas = sessaoService.getEncomendaService().listarPorCliente(clienteLogado.getId());
        lblResumoPedidosCliente.setText(minhas.size() + (minhas.size() == 1 ? " pedido" : " pedidos"));

        boxListaEncomendasCliente.getChildren().clear();
        if (minhas.isEmpty()) {
            VBox vazioCard = new VBox(8);
            vazioCard.setPadding(new Insets(14));
            EstiloUi.aplicarPainelBranco(vazioCard);

            Label lblVazio = new Label(
                    "Você ainda não possui encomendas. Informe seu código " + clienteLogado.getCodigoVinculo()
                            + " às lojas onde deseja comprar.");
            lblVazio.setTextFill(Color.web("#4B5563"));
            lblVazio.setFont(Font.font("System", 12.5));
            lblVazio.setWrapText(true);
            vazioCard.getChildren().add(lblVazio);
            boxListaEncomendasCliente.getChildren().add(vazioCard);
            return;
        }

        for (Encomenda enc : minhas) {
            boxListaEncomendasCliente.getChildren().add(criarCardPedidoCliente(enc));
        }
    }

    private VBox criarCardPedidoCliente(Encomenda enc) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(14));
        EstiloUi.aplicarPainelBranco(card);

        Optional<Empresa> optEmp = sessaoService.getUsuarioService().buscarEmpresaPorId(enc.getEmpresaId());
        String nomeEmpresa = optEmp.isPresent() ? optEmp.get().getNome() : "Empresa local";
        String bairroLoja = optEmp.isPresent() ? optEmp.get().getPontoBase().getNome() : "Vitória da Conquista";

        Label lblNome = new Label(enc.getNome());
        lblNome.setFont(Font.font("System", FontWeight.BOLD, 14));
        lblNome.setTextFill(Color.web("#111827"));

        Label lblOrigem = new Label("Enviado por: " + nomeEmpresa + " (Base: " + bairroLoja + ")");
        lblOrigem.setTextFill(Color.web("#4B5563"));
        lblOrigem.setFont(Font.font("System", 12));

        VBox infoEsq = new VBox(3, lblNome, lblOrigem);
        HBox.setHgrow(infoEsq, Priority.ALWAYS);

        Label badgeStatus = EstiloUi.criarBadgeStatus(enc.getStatus());

        HBox topo = new HBox(12, infoEsq, badgeStatus);
        topo.setAlignment(Pos.CENTER_LEFT);

        Label lblRotuloCodigo = new Label("Código de entrega:");
        lblRotuloCodigo.setFont(Font.font("System", FontWeight.BOLD, 11.5));
        lblRotuloCodigo.setTextFill(Color.web("#4B5563"));

        Label lblCodigo = new Label(enc.getCodigoEntrega());
        lblCodigo.setFont(Font.font("Monospaced", FontWeight.BOLD, 18));
        lblCodigo.setTextFill(Color.web("#1D3557"));

        Button btnCopiar = new Button("Copiar Código");
        EstiloUi.aplicarBotaoSecundario(btnCopiar);
        btnCopiar.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(enc.getCodigoEntrega());
            Clipboard.getSystemClipboard().setContent(content);
            MainController.notificar("Código " + enc.getCodigoEntrega() + " copiado!",
                    MainController.TipoToast.INFO);
        });

        HBox linhaCodigo = new HBox(10, lblCodigo, btnCopiar);
        linhaCodigo.setAlignment(Pos.CENTER_LEFT);
        VBox boxCodigo = new VBox(4, lblRotuloCodigo, linhaCodigo);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox rodape = new HBox(14, boxCodigo, spacer);
        rodape.setAlignment(Pos.CENTER_LEFT);

        if (enc.getStatus() == StatusEntrega.AGUARDANDO_CONFIRMACAO) {
            Button btnConfirmar = new Button("Confirmar Presença em Casa");
            EstiloUi.aplicarBotaoVerde(btnConfirmar);
            btnConfirmar.setOnAction(e -> {
                sessaoService.getEncomendaService().confirmarPresencaCliente(enc.getId());
                renderizarEncomendas();
                MainController.notificar(
                        "Presença confirmada para " + enc.getCodigoEntrega()
                                + "! A empresa já pode incluir na próxima rota.",
                        MainController.TipoToast.SUCESSO);
            });
            rodape.getChildren().add(btnConfirmar);
        } else if (enc.getStatus() == StatusEntrega.EM_ROTA) {
            String nomeEntregador = "Entregador";
            if (enc.getEntregadorId() != null) {
                Optional<Entregador> optEnt = sessaoService.getUsuarioService()
                        .buscarEntregadorPorId(enc.getEntregadorId());
                if (optEnt.isPresent()) {
                    nomeEntregador = optEnt.get().getNome();
                }
            }
            Label lblEmRota = new Label("Em rota com: " + nomeEntregador + "\nApresente o código ao receber.");
            lblEmRota.setFont(Font.font("System", FontWeight.BOLD, 12));
            lblEmRota.setTextFill(Color.web("#1E3A8A"));
            rodape.getChildren().add(lblEmRota);
        } else if (enc.getStatus() == StatusEntrega.CONFIRMADA) {
            rodape.getChildren().add(EstiloUi.criarBadge(
                    "Presença confirmada! Aguardando despacho.", "#DCFCE7", "#166534"));
        } else {
            rodape.getChildren().add(EstiloUi.criarBadge(
                    "Entrega concluída com sucesso.", "#E0E7FF", "#3730A3"));
        }

        card.getChildren().addAll(topo, new Separator(), rodape);
        return card;
    }
}
