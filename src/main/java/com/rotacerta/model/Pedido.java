package com.rotacerta.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Pedido de entrega cadastrado pela empresa com disponibilidade, reagendamento, codigo e historico
public class Pedido {
    private static final Random RANDOM = new Random();
    private static final DateTimeFormatter DATA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private String id, descricao, codigoConfirmacao, empresaId, clienteId, entregadorId;
    private String enderecoEntrega, horarioPrevisto, horarioSugerido, motivoReagendamento, recebidoPor;
    private LocalDate dataCadastro, dataPrevista, dataSugerida;
    private StatusPedido status;
    private boolean foiReagendado;
    private ArrayList<String> motivosInsucesso = new ArrayList<>();
    private ArrayList<String> historico = new ArrayList<>();

    public Pedido(String id, String descricao, String codigoConfirmacao,
                  String empresaId, String clienteId, String entregadorId,
                  String enderecoEntrega, LocalDate dataCadastro, LocalDate dataPrevista,
                  String horarioPrevisto, StatusPedido status) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID do pedido e obrigatorio.");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("Descricao do pedido e obrigatoria.");
        }
        this.id = id.trim();
        this.descricao = descricao.trim();
        this.codigoConfirmacao = (codigoConfirmacao == null || codigoConfirmacao.isBlank())
                ? gerarCodigoConfirmacao()
                : codigoConfirmacao.trim().toUpperCase();
        this.empresaId = empresaId == null ? "" : empresaId.trim();
        this.clienteId = clienteId == null ? "" : clienteId.trim();
        this.entregadorId = (entregadorId == null || entregadorId.isBlank()) ? null : entregadorId.trim();
        this.enderecoEntrega = enderecoEntrega == null ? "" : enderecoEntrega.trim();
        this.dataCadastro = dataCadastro != null ? dataCadastro : LocalDate.now();
        this.dataPrevista = dataPrevista != null ? dataPrevista : LocalDate.now();
        this.horarioPrevisto = (horarioPrevisto == null || horarioPrevisto.isBlank()) ? "14:00 - 18:00" : horarioPrevisto.trim();
        this.status = status != null ? status : StatusPedido.AGUARDANDO_CONFIRMACAO;
        this.horarioSugerido = "";
        this.motivoReagendamento = "";
        this.recebidoPor = "";
    }

    public static String gerarCodigoConfirmacao() {
        return "RC-" + (1000 + RANDOM.nextInt(9000));
    }

    public void registrarHistorico(String evento) {
        if (evento != null && !evento.isBlank()) {
            String agora = LocalDateTime.now().format(DATA_HORA_FMT);
            historico.add(agora + " - " + evento.trim());
        }
    }

    public void adicionarHistoricoDireto(List<String> itens) {
        if (itens != null) {
            for (String s : itens) {
                if (s != null && !s.isBlank()) {
                    historico.add(s.trim());
                }
            }
        }
    }

    public void adicionarMotivoInsucesso(String motivo) {
        if (motivo != null && !motivo.isBlank()) {
            motivosInsucesso.add(motivo.trim());
        }
    }

    public String getDataPrevistaFormatada() {
        return dataPrevista.format(DATA_FMT);
    }

    public String getDataHorarioResumo() {
        return getDataPrevistaFormatada() + " (" + horarioPrevisto + ")";
    }

    public String getSugestaoReagendamentoResumo() {
        if (dataSugerida == null) {
            return "";
        }
        String hora = (horarioSugerido == null || horarioSugerido.isBlank()) ? horarioPrevisto : horarioSugerido;
        return dataSugerida.format(DATA_FMT) + " (" + hora + ")";
    }

    public String getId() {
        return id;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        if (descricao != null && !descricao.isBlank()) {
            this.descricao = descricao.trim();
        }
    }

    public String getCodigoConfirmacao() {
        return codigoConfirmacao;
    }

    public String getEmpresaId() {
        return empresaId;
    }

    public String getClienteId() {
        return clienteId;
    }

    public String getEntregadorId() {
        return entregadorId;
    }

    public void setEntregadorId(String entregadorId) {
        this.entregadorId = (entregadorId == null || entregadorId.isBlank()) ? null : entregadorId.trim();
    }

    public String getEnderecoEntrega() {
        return enderecoEntrega;
    }

    public void setEnderecoEntrega(String enderecoEntrega) {
        this.enderecoEntrega = enderecoEntrega == null ? "" : enderecoEntrega.trim();
    }

    public LocalDate getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(LocalDate dataCadastro) {
        if (dataCadastro != null) {
            this.dataCadastro = dataCadastro;
        }
    }

    public LocalDate getDataPrevista() {
        return dataPrevista;
    }

    public void setDataPrevista(LocalDate dataPrevista) {
        if (dataPrevista != null) {
            this.dataPrevista = dataPrevista;
        }
    }

    public String getHorarioPrevisto() {
        return horarioPrevisto;
    }

    public void setHorarioPrevisto(String horarioPrevisto) {
        if (horarioPrevisto != null && !horarioPrevisto.isBlank()) {
            this.horarioPrevisto = horarioPrevisto.trim();
        }
    }

    public LocalDate getDataSugerida() {
        return dataSugerida;
    }

    public void setDataSugerida(LocalDate dataSugerida) {
        this.dataSugerida = dataSugerida;
    }

    public String getHorarioSugerido() {
        return horarioSugerido;
    }

    public void setHorarioSugerido(String horarioSugerido) {
        this.horarioSugerido = horarioSugerido == null ? "" : horarioSugerido.trim();
    }

    public String getMotivoReagendamento() {
        return motivoReagendamento;
    }

    public void setMotivoReagendamento(String motivoReagendamento) {
        this.motivoReagendamento = motivoReagendamento == null ? "" : motivoReagendamento.trim();
    }

    public String getRecebidoPor() {
        return recebidoPor;
    }

    public void setRecebidoPor(String recebidoPor) {
        this.recebidoPor = recebidoPor == null ? "" : recebidoPor.trim();
    }

    public StatusPedido getStatus() {
        return status;
    }

    public void setStatus(StatusPedido status) {
        if (status != null) {
            this.status = status;
        }
    }

    public boolean isFoiReagendado() {
        return foiReagendado;
    }

    public void setFoiReagendado(boolean foiReagendado) {
        this.foiReagendado = foiReagendado;
    }

    public ArrayList<String> getMotivosInsucesso() {
        return motivosInsucesso;
    }

    public int getTotalTentativasMalsucedidas() {
        return motivosInsucesso.size();
    }

    public ArrayList<String> getHistorico() {
        return historico;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Pedido)) return false;
        Pedido outro = (Pedido) obj;
        return this.id.equals(outro.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "[" + codigoConfirmacao + "] " + descricao + " - " + status.getDescricao();
    }
}
