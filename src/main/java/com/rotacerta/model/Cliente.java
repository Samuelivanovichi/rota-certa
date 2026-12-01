package com.rotacerta.model;

import java.util.ArrayList;

public class Cliente extends Usuario {
    private static final long serialVersionUID = 1L;
    private String endereco;
    private ArrayList<PessoaAutorizada> pessoasAutorizadas = new ArrayList<>();

    public Cliente(String id, String nome, String cpf, String telefone,
                   String email, String senha, String endereco) {
        super(id, nome, cpf, telefone, email, senha, PerfilUsuario.USUARIO);
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = endereco == null ? "" : endereco.trim(); }
    public ArrayList<PessoaAutorizada> getPessoasAutorizadas() { return pessoasAutorizadas; }
}
