package com.rotacerta.model;

public class Empresa extends Usuario {
    private static final long serialVersionUID = 1L;
    private String endereco;

    public Empresa(String id, String nome, String cnpj, String telefone,
                   String email, String senha, String endereco) {
        super(id, nome, cnpj, telefone, email, senha, PerfilUsuario.EMPRESA);
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public String getEndereco() { return endereco; }
}
