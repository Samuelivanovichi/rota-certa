package com.rotacerta.model;

/**
 * Perfis de acesso disponíveis no sistema Rota Certa.
 * Cada perfil define as permissões, telas e fluxos apresentados na interface.
 */
public enum PerfilUsuario {
    EMPRESA("Empresa"),
    CLIENTE("Cliente"),
    ENTREGADOR("Entregador");

    private final String descricao;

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
