package com.rotacerta.model;

import java.security.SecureRandom;
import java.util.Objects;

/**
 * Representa uma encomenda vinculada a uma empresa remetente e a um cliente destinatário.
 * O {@code entregadorId} permanece {@code null} até o despacho pela frota da empresa ou
 * aceite pelo mural aberto do Rota Certa ({@code publicadaNoRotaCerta == true}).
 */
public class Encomenda {
    private static final SecureRandom RANDOM = new SecureRandom();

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
            throw new IllegalArgumentException("ID da encomenda é obrigatório");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome da encomenda é obrigatório");
        }
        if (empresaId == null || empresaId.isBlank()) {
            throw new IllegalArgumentException("Empresa remetente é obrigatória");
        }
        if (clienteId == null || clienteId.isBlank()) {
            throw new IllegalArgumentException("Cliente destinatário é obrigatório");
        }
        this.id = id.trim();
        this.nome = nome.trim();
        this.codigoEntrega = (codigoEntrega == null || codigoEntrega.isBlank())
                ? gerarCodigoPadrao()
                : codigoEntrega.trim().toUpperCase();
        this.empresaId = empresaId.trim();
        this.clienteId = clienteId.trim();
        this.entregadorId = (entregadorId == null || entregadorId.isBlank()) ? null : entregadorId.trim();
        this.status = Objects.requireNonNull(status, "Status da entrega é obrigatório");
        this.publicadaNoRotaCerta = publicadaNoRotaCerta;
    }

    /**
     * Gera um código de entrega amigável no formato RC-XXXX (4 dígitos).
     */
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
            throw new IllegalArgumentException("Nome da encomenda não pode ser vazio");
        }
        this.nome = nome.trim();
    }

    public String getCodigoEntrega() {
        return codigoEntrega;
    }

    public void setCodigoEntrega(String codigoEntrega) {
        if (codigoEntrega == null || codigoEntrega.isBlank()) {
            throw new IllegalArgumentException("Código de entrega não pode ser vazio");
        }
        this.codigoEntrega = codigoEntrega.trim().toUpperCase();
    }

    public String getEmpresaId() {
        return empresaId;
    }

    public void setEmpresaId(String empresaId) {
        this.empresaId = Objects.requireNonNull(empresaId, "empresaId não pode ser nulo").trim();
    }

    public String getClienteId() {
        return clienteId;
    }

    public void setClienteId(String clienteId) {
        this.clienteId = Objects.requireNonNull(clienteId, "clienteId não pode ser nulo").trim();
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
        this.status = Objects.requireNonNull(status, "Status não pode ser nulo");
    }

    public boolean isPublicadaNoRotaCerta() {
        return publicadaNoRotaCerta;
    }

    public void setPublicadaNoRotaCerta(boolean publicadaNoRotaCerta) {
        this.publicadaNoRotaCerta = publicadaNoRotaCerta;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Encomenda encomenda)) return false;
        return Objects.equals(id, encomenda.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return codigoEntrega + " — " + nome + " (" + status.getDescricao() + ")";
    }
}
