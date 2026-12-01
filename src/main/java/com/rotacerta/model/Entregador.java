package com.rotacerta.model;

public class Entregador extends Usuario {
    private static final long serialVersionUID = 1L;
    private String veiculo;
    private boolean disponivel;

    public Entregador(String id, String nome, String cpf, String telefone,
                      String email, String senha, String veiculo, boolean disponivel) {
        super(id, nome, cpf, telefone, email, senha, PerfilUsuario.ENTREGADOR);
        this.veiculo = (veiculo == null || veiculo.isBlank()) ? "Moto" : veiculo.trim();
        this.disponivel = disponivel;
    }

    public String getVeiculo() { return veiculo; }
    public boolean isDisponivel() { return disponivel; }
    public void setDisponivel(boolean disponivel) { this.disponivel = disponivel; }
}
