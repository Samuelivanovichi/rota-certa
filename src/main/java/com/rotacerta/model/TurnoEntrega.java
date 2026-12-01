package com.rotacerta.model;

// Janelas de horario disponiveis para o cliente confirmar recebimento
public enum TurnoEntrega {
    MANHA("Manhã (08h às 12h)"),
    TARDE("Tarde (13h às 18h)"),
    NOITE("Noite (18h às 21h)");

    private String descricao;

    TurnoEntrega(String descricao) {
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
