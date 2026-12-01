package com.rotacerta.model;

// Empresa que cadastra, atribui e acompanha entregas
public class Empresa extends Usuario {
    private String endereco;

    public Empresa(String id, String nome, String cnpj, String telefone,
                   String email, String senha, String endereco) {
        super(id, nome, cnpj, telefone, email, senha, PerfilUsuario.EMPRESA);
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco == null ? "" : endereco.trim();
    }
}
