package com.rotacerta.model;

// Loja local de Vitoria da Conquista que gerencia suas entregas
public class Empresa extends Usuario {
    private String cnpj, endereco;
    private BairroConquista bairro;

    public Empresa(String id, String nome, String login, String senha,
                   String cnpj, String endereco, BairroConquista bairro) {
        super(id, nome, login, senha, PerfilUsuario.EMPRESA);
        if (bairro == null) {
            throw new IllegalArgumentException("Bairro da empresa e obrigatorio.");
        }
        this.cnpj = cnpj == null ? "" : cnpj.trim();
        this.endereco = (endereco == null || endereco.isBlank()) ? bairro.getNome() : endereco.trim();
        this.bairro = bairro;
    }

    public String getCnpj() {
        return cnpj;
    }

    public void setCnpj(String cnpj) {
        this.cnpj = cnpj == null ? "" : cnpj.trim();
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public BairroConquista getBairro() {
        return bairro;
    }

    public void setBairro(BairroConquista bairro) {
        if (bairro == null) {
            throw new IllegalArgumentException("Bairro nao pode ser nulo.");
        }
        this.bairro = bairro;
    }

    public String getEnderecoCompleto() {
        return endereco + " - " + bairro.getNome();
    }

    @Override
    public String getResumoContextual() {
        return "Bairro: " + bairro.getNome();
    }
}
