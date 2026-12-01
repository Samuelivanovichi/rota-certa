package com.rotacerta.model;

import java.util.Objects;

/**
 * Representa uma empresa/comércio local de Vitória da Conquista que origina entregas.
 * O pontoBase define o nó de partida e retorno de todas as rotas da loja.
 */
public class Empresa extends Usuario {
    private String cnpj;
    private PontoMapa pontoBase;

    public Empresa(String id, String nome, String login, String senha, String cnpj, PontoMapa pontoBase) {
        super(id, nome, login, senha, PerfilUsuario.EMPRESA);
        this.cnpj = cnpj == null ? "" : cnpj.trim();
        this.pontoBase = Objects.requireNonNull(pontoBase, "Ponto base da empresa é obrigatório");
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
        this.pontoBase = Objects.requireNonNull(pontoBase, "Ponto base não pode ser nulo");
    }

    @Override
    public String getResumoContextual() {
        return "Base: " + pontoBase.getNome();
    }
}
