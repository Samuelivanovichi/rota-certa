package com.rotacerta.model;

// Classe mae dos usuarios do Rota Certa
public abstract class Usuario {
    private String id, nome, login, senha;
    private PerfilUsuario perfil;

    protected Usuario(String id, String nome, String login, String senha, PerfilUsuario perfil) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID do usuario e obrigatorio.");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome do usuario e obrigatorio.");
        }
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login do usuario e obrigatorio.");
        }
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Senha do usuario e obrigatoria.");
        }
        if (perfil == null) {
            throw new IllegalArgumentException("Perfil do usuario e obrigatorio.");
        }
        this.id = id.trim();
        this.nome = nome.trim();
        this.login = login.trim();
        this.senha = senha;
        this.perfil = perfil;
    }

    public String getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome nao pode ser vazio.");
        }
        this.nome = nome.trim();
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login nao pode ser vazio.");
        }
        this.login = login.trim();
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Senha nao pode ser vazia.");
        }
        this.senha = senha;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    public abstract String getResumoContextual();

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Usuario)) {
            return false;
        }
        Usuario outro = (Usuario) obj;
        return this.id.equals(outro.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "[" + perfil.getDescricao() + "] " + nome;
    }
}
