package com.rotacerta.model;

// Classe mae dos 3 perfis do sistema: Usuario (Cliente), Empresa e Entregador
public abstract class Usuario {
    private String id, nome, documento, telefone, email, senha;
    private PerfilUsuario perfil;

    public Usuario(String id, String nome, String documento, String telefone,
                   String email, String senha, PerfilUsuario perfil) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID do usuario e obrigatorio.");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome e obrigatorio.");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("E-mail e obrigatorio.");
        }
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Senha e obrigatoria.");
        }
        this.id = id.trim();
        this.nome = nome.trim();
        this.documento = documento == null ? "" : documento.trim();
        this.telefone = telefone == null ? "" : telefone.trim();
        this.email = email.trim().toLowerCase();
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
        if (nome != null && !nome.isBlank()) {
            this.nome = nome.trim();
        }
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento == null ? "" : documento.trim();
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone == null ? "" : telefone.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email != null && !email.isBlank()) {
            this.email = email.trim().toLowerCase();
        }
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        if (senha != null && !senha.isBlank()) {
            this.senha = senha;
        }
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Usuario)) return false;
        Usuario outro = (Usuario) obj;
        return this.id.equals(outro.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "[" + perfil.getDescricao() + "] " + nome + " (" + email + ")";
    }
}
