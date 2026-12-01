package com.rotacerta.model;

import java.io.Serializable;

// Classe mae dos 3 perfis do sistema
public abstract class Usuario implements Serializable {
    private static final long serialVersionUID = 1L;
    private String id, nome, documento, telefone, email, senha;
    private PerfilUsuario perfil;

    public Usuario(String id, String nome, String documento, String telefone,
                   String email, String senha, PerfilUsuario perfil) {
        if (nome == null || nome.isBlank()) throw new IllegalArgumentException("Nome é obrigatório.");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("E-mail é obrigatório.");
        if (senha == null || senha.isBlank()) throw new IllegalArgumentException("Senha é obrigatória.");
        this.id = id.trim();
        this.nome = nome.trim();
        this.documento = documento == null ? "" : documento.trim();
        this.telefone = telefone == null ? "" : telefone.trim();
        this.email = email.trim().toLowerCase();
        this.senha = senha;
        this.perfil = perfil;
    }

    public String getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome.trim(); }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento == null ? "" : documento.trim(); }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone == null ? "" : telefone.trim(); }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public PerfilUsuario getPerfil() { return perfil; }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Usuario && id.equals(((Usuario) obj).id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() { return "[" + perfil.getDescricao() + "] " + nome + " (" + email + ")"; }
}
