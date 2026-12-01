package com.rotacerta.model;

import java.util.ArrayList;

// Usuario (Cliente) destinatario das entregas
public class Cliente extends Usuario {
    private String endereco;
    private ArrayList<PessoaAutorizada> pessoasAutorizadas = new ArrayList<>();

    public Cliente(String id, String nome, String cpf, String telefone,
                   String email, String senha, String endereco) {
        super(id, nome, cpf, telefone, email, senha, PerfilUsuario.USUARIO);
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public ArrayList<PessoaAutorizada> getPessoasAutorizadas() {
        return pessoasAutorizadas;
    }

    public void adicionarPessoaAutorizada(PessoaAutorizada pessoa) {
        if (pessoa != null) {
            pessoasAutorizadas.add(pessoa);
        }
    }

    public void removerPessoaAutorizada(String pessoaId) {
        for (int i = 0; i < pessoasAutorizadas.size(); i++) {
            if (pessoasAutorizadas.get(i).getId().equals(pessoaId)) {
                pessoasAutorizadas.remove(i);
                break;
            }
        }
    }
}
