package com.rotacerta.model;

// Entregador responsavel pelas entregas atribuidas pela empresa
public class Entregador extends Usuario {
    private String veiculo;
    private boolean disponivel;

    public Entregador(String id, String nome, String cpf, String telefone,
                      String email, String senha, String veiculo, boolean disponivel) {
        super(id, nome, cpf, telefone, email, senha, PerfilUsuario.ENTREGADOR);
        this.veiculo = (veiculo == null || veiculo.isBlank()) ? "Moto" : veiculo.trim();
        this.disponivel = disponivel;
    }

    public String getVeiculo() {
        return veiculo;
    }

    public void setVeiculo(String veiculo) {
        if (veiculo != null && !veiculo.isBlank()) {
            this.veiculo = veiculo.trim();
        }
    }

    public boolean isDisponivel() {
        return disponivel;
    }

    public void setDisponivel(boolean disponivel) {
        this.disponivel = disponivel;
    }
}
