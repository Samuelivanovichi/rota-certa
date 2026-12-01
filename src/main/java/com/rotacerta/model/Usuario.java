package com.rotacerta.model;

import java.util.Objects;

/**
 * Entidade base abstrata para todos os atores autenticáveis do sistema Rota Certa.
 */
public abstract class Usuario {
    private final String id;
    private String nome;
    private String login;
    private String senha;
    private final PerfilUsuario perfil;

    protected Usuario(String id, String nome, String login, String senha, PerfilUsuario perfil) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID do usuário é obrigatório");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome do usuário é obrigatório");
        }
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login do usuário é obrigatório");
        }
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Senha do usuário é obrigatória");
        }
        this.id = id.trim();
        this.nome = nome.trim();
        this.login = login.trim();
        this.senha = senha;
        this.perfil = Objects.requireNonNull(perfil, "Perfil do usuário é obrigatório");
    }

    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome não pode ser vazio");
        }
        this.nome = nome.trim();
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login não pode ser vazio");
        }
        this.login = login.trim();
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Senha não pode ser vazia");
        }
        this.senha = senha;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    /**
     * Resumo legível do perfil e contexto para exibição na barra lateral e seletores.
     */
    public abstract String getResumoContextual();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Usuario usuario)) return false;
        return Objects.equals(id, usuario.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "[" + perfil.getDescricao() + "] " + nome;
    }
}
