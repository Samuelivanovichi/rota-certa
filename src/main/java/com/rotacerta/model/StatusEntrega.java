package com.rotacerta.model;

/**
 * Ciclo de vida de uma encomenda dentro do fluxo logístico do Rota Certa.
 */
public enum StatusEntrega {
    AGUARDANDO_CONFIRMACAO("Aguardando Confirmação"),
    CONFIRMADA("Confirmada"),
    EM_ROTA("Em Rota"),
    ENTREGUE("Entregue");

    private final String descricao;

    StatusEntrega(String descricao) {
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
