package com.rotacerta.model;

// Situacao da encomenda no fluxo de confirmacao e entrega
public enum StatusEntrega {
    AGUARDANDO_CONFIRMACAO("Aguardando Confirmação"),
    CONFIRMADA("Presença Confirmada"),
    REAGENDADA("Reagendada pelo Cliente"),
    EM_ROTA("Em Rota"),
    ENTREGUE("Entregue"),
    TENTATIVA_FRUSTRADA("Tentativa Frustrada");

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
