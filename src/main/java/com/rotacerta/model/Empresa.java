package com.rotacerta.model;

/**
 * Representa uma loja ou empresa cadastrada no sistema.
 */
public class Empresa extends Usuario {
    private String cnpj;
    private PontoMapa pontoBase;

    public Empresa(String id, String nome, String login, String senha, String cnpj, PontoMapa pontoBase) {
        super(id, nome, login, senha, PerfilUsuario.EMPRESA);
        if (pontoBase == null) {
            throw new IllegalArgumentException("Ponto base da empresa é obrigatório.");
        }
        this.cnpj = cnpj == null ? "" : cnpj.trim();
        this.pontoBase = pontoBase;
    }

    public String getCnpj() {
        return cnpj;
    }

    public void setCnpj(String cnpj) {
        this.cnpj = cnpj == null ? "" : cnpj.trim();
    }

    public PontoMapa getPontoBase() {
        return pontoBase;
    }

    public void setPontoBase(PontoMapa pontoBase) {
        if (pontoBase == null) {
            throw new IllegalArgumentException("Ponto base não pode ser nulo.");
        }
        this.pontoBase = pontoBase;
    }

    @Override
    public String getResumoContextual() {
        return "Base: " + pontoBase.getNome();
    }
}
