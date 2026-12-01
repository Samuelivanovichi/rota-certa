package com.rotacerta.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Encomenda com data, turno, confirmacao de presenca e historico de eventos
public class Encomenda {
    private static final Random RANDOM = new Random();
    private static final DateTimeFormatter DATA_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA_FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private String id, nome, codigoEntrega, empresaId, clienteId, entregadorId, observacaoRecebimento;
    private LocalDate dataPrevista;
    private TurnoEntrega turno;
    private StatusEntrega status;
    private boolean publicadaNoRotaCerta;
    private int viagensEvitadas, tentativasFrustradas;
    private ArrayList<String> historico = new ArrayList<>();

    public Encomenda(String id, String nome, String codigoEntrega, String empresaId,
                     String clienteId, String entregadorId, LocalDate dataPrevista,
                     TurnoEntrega turno, StatusEntrega status, String observacaoRecebimento,
                     boolean publicadaNoRotaCerta, int viagensEvitadas, int tentativasFrustradas,
                     List<String> historico) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID da encomenda e obrigatorio.");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Descricao da encomenda e obrigatoria.");
        }
        if (empresaId == null || empresaId.isBlank()) {
            throw new IllegalArgumentException("Empresa e obrigatoria.");
        }
        if (clienteId == null || clienteId.isBlank()) {
            throw new IllegalArgumentException("Cliente e obrigatorio.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status e obrigatorio.");
        }

        this.id = id.trim();
        this.nome = nome.trim();
        this.codigoEntrega = (codigoEntrega == null || codigoEntrega.isBlank())
                ? gerarCodigoPadrao()
                : codigoEntrega.trim().toUpperCase();
        this.empresaId = empresaId.trim();
        this.clienteId = clienteId.trim();
        this.entregadorId = (entregadorId == null || entregadorId.isBlank()) ? null : entregadorId.trim();
        this.dataPrevista = dataPrevista != null ? dataPrevista : LocalDate.now();
        this.turno = turno != null ? turno : TurnoEntrega.TARDE;
        this.status = status;
        this.observacaoRecebimento = observacaoRecebimento == null ? "" : observacaoRecebimento.trim();
        this.publicadaNoRotaCerta = publicadaNoRotaCerta;
        this.viagensEvitadas = Math.max(0, viagensEvitadas);
        this.tentativasFrustradas = Math.max(0, tentativasFrustradas);

        if (historico != null) {
            for (String item : historico) {
                if (item != null && !item.isBlank()) {
                    this.historico.add(item.trim());
                }
            }
        }
    }

    public static String gerarCodigoPadrao() {
        return "RC-" + (1000 + RANDOM.nextInt(9000));
    }

    public void registrarEvento(String descricao) {
        if (descricao != null && !descricao.isBlank()) {
            String carimbo = LocalDateTime.now().format(DATA_HORA_FMT);
            historico.add(carimbo + " - " + descricao.trim());
        }
    }

    public String getDataFormatada() {
        return dataPrevista.format(DATA_FMT);
    }

    public String getAgendamentoResumo() {
        return getDataFormatada() + " • " + turno.getDescricao();
    }

    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome != null && !nome.isBlank()) {
            this.nome = nome.trim();
        }
    }

    public String getCodigoEntrega() {
        return codigoEntrega;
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

    public LocalDate getDataPrevista() {
        return dataPrevista;
    }

    public void setDataPrevista(LocalDate dataPrevista) {
        if (dataPrevista != null) {
            this.dataPrevista = dataPrevista;
        }
    }

    public TurnoEntrega getTurno() {
        return turno;
    }

    public void setTurno(TurnoEntrega turno) {
        if (turno != null) {
            this.turno = turno;
        }
    }

    public StatusEntrega getStatus() {
        return status;
    }

    public void setStatus(StatusEntrega status) {
        if (status != null) {
            this.status = status;
        }
    }

    public String getObservacaoRecebimento() {
        return observacaoRecebimento;
    }

    public void setObservacaoRecebimento(String observacaoRecebimento) {
        this.observacaoRecebimento = observacaoRecebimento == null ? "" : observacaoRecebimento.trim();
    }

    public boolean isPublicadaNoRotaCerta() {
        return publicadaNoRotaCerta;
    }

    public void setPublicadaNoRotaCerta(boolean publicadaNoRotaCerta) {
        this.publicadaNoRotaCerta = publicadaNoRotaCerta;
    }

    public int getViagensEvitadas() {
        return viagensEvitadas;
    }

    public void incrementarViagensEvitadas() {
        this.viagensEvitadas++;
    }

    public int getTentativasFrustradas() {
        return tentativasFrustradas;
    }

    public void incrementarTentativasFrustradas() {
        this.tentativasFrustradas++;
    }

    public ArrayList<String> getHistorico() {
        return new ArrayList<>(historico);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Encomenda)) {
            return false;
        }
        Encomenda outra = (Encomenda) obj;
        return this.id.equals(outra.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "[" + codigoEntrega + "] " + nome + " (" + status.getDescricao() + ")";
    }
}
