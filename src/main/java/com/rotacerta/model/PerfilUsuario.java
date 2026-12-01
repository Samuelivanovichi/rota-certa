package com.rotacerta.model;

// Tipos de usuario do sistema
public enum PerfilUsuario {
    EMPRESA("Empresa"),
    CLIENTE("Cliente"),
    ENTREGADOR("Entregador");

    private String descricao;

    PerfilUsuario(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toString() {
        return descricao;
    }
}
