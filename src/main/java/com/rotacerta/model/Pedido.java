package com.rotacerta.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public class Pedido implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Random RANDOM = new Random();
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private String id, descricao, codigoConfirmacao, empresaId, clienteId, entregadorId;
    private String enderecoEntrega, horarioPrevisto, horarioSugerido = "", motivoReagendamento = "", recebidoPor = "";
    private LocalDate dataCadastro, dataPrevista, dataSugerida;
    private StatusPedido status;
    private boolean foiReagendado;
    private boolean entregadorAceitou;
    private boolean liberouTroca;
    private ArrayList<String> motivosInsucesso = new ArrayList<>();
    private ArrayList<String> historico = new ArrayList<>();

    public Pedido(String id, String descricao, String codigoConfirmacao, String empresaId,
                  String clienteId, String entregadorId, String enderecoEntrega,
                  LocalDate dataCadastro, LocalDate dataPrevista, String horarioPrevisto, StatusPedido status) {
        this.id = id;
        this.descricao = descricao == null ? "" : descricao.trim();
        this.codigoConfirmacao = (codigoConfirmacao == null || codigoConfirmacao.isBlank())
                ? gerarCodigo() : codigoConfirmacao.trim().toUpperCase();
        this.empresaId = empresaId;
        this.clienteId = clienteId;
        this.entregadorId = entregadorId;
        this.enderecoEntrega = enderecoEntrega == null ? "" : enderecoEntrega.trim();
        this.dataCadastro = dataCadastro != null ? dataCadastro : LocalDate.now();
        this.dataPrevista = dataPrevista != null ? dataPrevista : LocalDate.now();
        this.horarioPrevisto = (horarioPrevisto == null || horarioPrevisto.isBlank()) ? "14:00 - 18:00" : horarioPrevisto;
        this.status = status != null ? status : StatusPedido.AGUARDANDO_CONFIRMACAO;
    }

    public static String gerarCodigo() {
        return "RC-" + (1000 + RANDOM.nextInt(9000));
    }

    public void registrarHistorico(String evento) {
        historico.add(LocalDateTime.now().format(FORMATO_HORA) + " - " + evento);
    }

    public void adicionarMotivoInsucesso(String motivo) {
        if (motivo != null && !motivo.isBlank()) {
            motivosInsucesso.add(motivo.trim());
        }
    }

    public String getDataHorarioResumo() {
        return dataPrevista.format(FORMATO_DATA) + " (" + horarioPrevisto + ")";
    }

    public String getSugestaoReagendamentoResumo() {
        if (dataSugerida == null) return "";
        String hora = horarioSugerido.isBlank() ? horarioPrevisto : horarioSugerido;
        return dataSugerida.format(FORMATO_DATA) + " (" + hora + ")";
    }

    public String getId() { return id; }
    public String getDescricao() { return descricao; }
    public String getCodigoConfirmacao() { return codigoConfirmacao; }
    public String getEmpresaId() { return empresaId; }
    public String getClienteId() { return clienteId; }
    public String getEntregadorId() { return entregadorId; }
    public void setEntregadorId(String entregadorId) { this.entregadorId = entregadorId; }
    public String getEnderecoEntrega() { return enderecoEntrega; }
    public LocalDate getDataCadastro() { return dataCadastro; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public void setDataPrevista(LocalDate dataPrevista) { this.dataPrevista = dataPrevista; }
    public String getHorarioPrevisto() { return horarioPrevisto; }
    public void setHorarioPrevisto(String horarioPrevisto) { this.horarioPrevisto = horarioPrevisto; }
    public LocalDate getDataSugerida() { return dataSugerida; }
    public void setDataSugerida(LocalDate dataSugerida) { this.dataSugerida = dataSugerida; }
    public String getHorarioSugerido() { return horarioSugerido; }
    public void setHorarioSugerido(String horarioSugerido) { this.horarioSugerido = horarioSugerido == null ? "" : horarioSugerido; }
    public String getMotivoReagendamento() { return motivoReagendamento; }
    public void setMotivoReagendamento(String motivoReagendamento) { this.motivoReagendamento = motivoReagendamento == null ? "" : motivoReagendamento.trim(); }
    public String getRecebidoPor() { return recebidoPor; }
    public void setRecebidoPor(String recebidoPor) { this.recebidoPor = recebidoPor == null ? "" : recebidoPor.trim(); }
    public StatusPedido getStatus() { return status; }
    public void setStatus(StatusPedido status) { this.status = status; }
    public boolean isFoiReagendado() { return foiReagendado; }
    public void setFoiReagendado(boolean foiReagendado) { this.foiReagendado = foiReagendado; }
    public boolean isEntregadorAceitou() { return entregadorAceitou; }
    public void setEntregadorAceitou(boolean entregadorAceitou) { this.entregadorAceitou = entregadorAceitou; }
    public boolean isLiberouTroca() { return liberouTroca; }
    public void setLiberouTroca(boolean liberouTroca) { this.liberouTroca = liberouTroca; }

    public List<String> getMotivosInsucesso() { return Collections.unmodifiableList(motivosInsucesso); }
    public List<String> getHistorico() { return Collections.unmodifiableList(historico); }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Pedido && Objects.equals(id, ((Pedido) obj).id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return descricao + " - " + status.getDescricao();
    }
}