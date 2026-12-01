package com.rotacerta.model;

import java.util.Random;

/**
 * Representa uma encomenda cadastrada por uma empresa para um cliente.
 */
public class Encomenda {
    private static final Random RANDOM = new Random();

    private final String id;
    private String nome;
    private String codigoEntrega;
    private String empresaId;
    private String clienteId;
    private String entregadorId;
    private StatusEntrega status;
    private boolean publicadaNoRotaCerta;

    public Encomenda(
            String id,
            String nome,
            String codigoEntrega,
            String empresaId,
            String clienteId,
            String entregadorId,
            StatusEntrega status) {
        this(id, nome, codigoEntrega, empresaId, clienteId, entregadorId, status, false);
    }

    public Encomenda(
            String id,
            String nome,
            String codigoEntrega,
            String empresaId,
            String clienteId,
            String entregadorId,
            StatusEntrega status,
            boolean publicadaNoRotaCerta) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID da encomenda é obrigatório.");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome da encomenda é obrigatório.");
        }
        if (empresaId == null || empresaId.isBlank()) {
            throw new IllegalArgumentException("Empresa remetente é obrigatória.");
        }
        if (clienteId == null || clienteId.isBlank()) {
            throw new IllegalArgumentException("Cliente destinatário é obrigatório.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status da entrega é obrigatório.");
        }
        this.id = id.trim();
        this.nome = nome.trim();
        this.codigoEntrega = (codigoEntrega == null || codigoEntrega.isBlank())
                ? gerarCodigoPadrao()
                : codigoEntrega.trim().toUpperCase();
        this.empresaId = empresaId.trim();
        this.clienteId = clienteId.trim();
        this.entregadorId = (entregadorId == null || entregadorId.isBlank()) ? null : entregadorId.trim();
        this.status = status;
        this.publicadaNoRotaCerta = publicadaNoRotaCerta;
    }

    public static String gerarCodigoPadrao() {
        int numero = 1000 + RANDOM.nextInt(9000);
        return "RC-" + numero;
    }

    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome da encomenda não pode ser vazio.");
        }
        this.nome = nome.trim();
    }

    public String getCodigoEntrega() {
        return codigoEntrega;
    }

    public void setCodigoEntrega(String codigoEntrega) {
        if (codigoEntrega == null || codigoEntrega.isBlank()) {
            throw new IllegalArgumentException("Código de entrega não pode ser vazio.");
        }
        this.codigoEntrega = codigoEntrega.trim().toUpperCase();
    }

    public String getEmpresaId() {
        return empresaId;
    }

    public void setEmpresaId(String empresaId) {
        if (empresaId == null || empresaId.isBlank()) {
            throw new IllegalArgumentException("empresaId não pode ser nulo.");
        }
        this.empresaId = empresaId.trim();
    }

    public String getClienteId() {
        return clienteId;
    }

    public void setClienteId(String clienteId) {
        if (clienteId == null || clienteId.isBlank()) {
            throw new IllegalArgumentException("clienteId não pode ser nulo.");
        }
        this.clienteId = clienteId.trim();
    }

    public String getEntregadorId() {
        return entregadorId;
    }

    public void setEntregadorId(String entregadorId) {
        this.entregadorId = (entregadorId == null || entregadorId.isBlank()) ? null : entregadorId.trim();
    }

    public StatusEntrega getStatus() {
        return status;
    }

    public void setStatus(StatusEntrega status) {
        if (status == null) {
            throw new IllegalArgumentException("Status não pode ser nulo.");
        }
        this.status = status;
    }

    public boolean isPublicadaNoRotaCerta() {
        return publicadaNoRotaCerta;
    }

    public void setPublicadaNoRotaCerta(boolean publicadaNoRotaCerta) {
        this.publicadaNoRotaCerta = publicadaNoRotaCerta;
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
        return codigoEntrega + " - " + nome + " (" + status.getDescricao() + ")";
    }
}
