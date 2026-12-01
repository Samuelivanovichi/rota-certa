package com.rotacerta.model;

public enum StatusPedido {
    AGUARDANDO_CONFIRMACAO("Aguardando confirmação"),
    CONFIRMADO("Confirmado"),
    PENDENTE("Pendente"),
    INDISPONIVEL("Indisponível"),
    REAGENDAMENTO_SOLICITADO("Reagendamento solicitado"),
    REAGENDADO("Reagendado"),
    EM_ROTA("Em rota / tentativa"),
    ENTREGUE("Entregue"),
    NAO_REALIZADO("Não realizado");

    private String descricao;

    StatusPedido(String descricao) {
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
