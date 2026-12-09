package com.rotacerta.model;

import java.util.ArrayList;

public class Empresa extends Usuario {
    private static final long serialVersionUID = 1L;
    private String endereco;
    private ArrayList<String> clientesIds = new ArrayList<>();
    private ArrayList<String> entregadoresIds = new ArrayList<>();

    public Empresa(String id, String nome, String cnpj, String telefone,
                   String email, String senha, String endereco) {
        super(id, nome, cnpj, telefone, email, senha, PerfilUsuario.EMPRESA);
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public String getEndereco() { return endereco; }

    public ArrayList<String> getClientesIds() {
        if (clientesIds == null) clientesIds = new ArrayList<>();
        return clientesIds;
    }

    public ArrayList<String> getEntregadoresIds() {
        if (entregadoresIds == null) entregadoresIds = new ArrayList<>();
        return entregadoresIds;
    }

    public boolean possuiCliente(String clienteId) {
        return clienteId != null && getClientesIds().contains(clienteId);
    }

    public boolean possuiEntregador(String entregadorId) {
        return entregadorId != null && getEntregadoresIds().contains(entregadorId);
    }

    public void vincularCliente(String clienteId) {
        if (clienteId != null && !clienteId.isBlank() && !getClientesIds().contains(clienteId)) {
            getClientesIds().add(clienteId);
        }
    }

    public void vincularEntregador(String entregadorId) {
        if (entregadorId != null && !entregadorId.isBlank() && !getEntregadoresIds().contains(entregadorId)) {
            getEntregadoresIds().add(entregadorId);
        }
    }
}
