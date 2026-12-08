package com.rotacerta.model;

public class Entregador extends Usuario {
    private static final long serialVersionUID = 1L;
    private String veiculo;
    private boolean disponivel;
    private int limiteEntregas;

    public Entregador(String id, String nome, String cpf, String telefone,
                      String email, String senha, String veiculo, boolean disponivel) {
        this(id, nome, cpf, telefone, email, senha, veiculo, disponivel, 3);
    }

    public Entregador(String id, String nome, String cpf, String telefone,
                      String email, String senha, String veiculo, boolean disponivel, int limiteEntregas) {
        super(id, nome, cpf, telefone, email, senha, PerfilUsuario.ENTREGADOR);
        this.veiculo = (veiculo == null || veiculo.isBlank()) ? "Moto" : veiculo.trim();
        this.disponivel = disponivel;
        this.limiteEntregas = limiteEntregas > 0 ? limiteEntregas : 3;
    }

    public String getVeiculo() { return veiculo; }
    public boolean isDisponivel() { return disponivel; }
    public void setDisponivel(boolean disponivel) { this.disponivel = disponivel; }

    public int getLimiteEntregas() { return limiteEntregas > 0 ? limiteEntregas : 3; }

    public void setLimiteEntregas(int limiteEntregas) {
        if (limiteEntregas > 0) this.limiteEntregas = limiteEntregas;
    }
}
