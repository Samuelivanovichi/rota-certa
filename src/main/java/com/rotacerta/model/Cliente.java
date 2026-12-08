package com.rotacerta.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    public List<PessoaAutorizada> getPessoasAutorizadas() {
        return Collections.unmodifiableList(pessoasAutorizadas);
    }

    public void adicionarPessoaAutorizada(PessoaAutorizada pessoa) {
        if (pessoa == null) throw new IllegalArgumentException("Pessoa autorizada inválida.");
        pessoasAutorizadas.add(pessoa);
    }

    public boolean removerPessoaAutorizadaPorId(String pessoaId) {
        if (pessoaId == null) return false;
        return pessoasAutorizadas.removeIf(p -> pessoaId.equals(p.getId()));
    }
}