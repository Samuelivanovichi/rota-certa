package com.rotacerta.model;

public enum PerfilUsuario {
    USUARIO("Usuário (Cliente)"),
    EMPRESA("Empresa"),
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
