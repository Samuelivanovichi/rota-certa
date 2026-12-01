package com.rotacerta.model;

// Situacao da encomenda no sistema
public enum StatusEntrega {
    AGUARDANDO_CONFIRMACAO("Aguardando Confirmação"),
    CONFIRMADA("Confirmada"),
    EM_ROTA("Em Rota"),
    ENTREGUE("Entregue");

    private String descricao;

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
