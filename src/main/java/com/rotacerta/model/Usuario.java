package com.rotacerta.model;

import java.io.Serializable;
import java.util.Objects;

public abstract class Usuario implements Serializable {
    private static final long serialVersionUID = 1L;
    private String id, nome, documento, telefone, email, senha;
    private PerfilUsuario perfil;

    public Usuario(String id, String nome, String documento, String telefone,
                   String email, String senha, PerfilUsuario perfil) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("ID é obrigatório.");
        if (perfil == null) throw new IllegalArgumentException("Perfil é obrigatório.");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("E-mail é obrigatório.");
        this.id = id.trim();
        this.perfil = perfil;
        this.email = email.trim().toLowerCase();
        setNome(nome);
        setSenha(senha);
        setDocumento(documento);
        setTelefone(telefone);
    }

    public String getId() { return id; }
    public String getNome() { return nome; }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) throw new IllegalArgumentException("Nome é obrigatório.");
        this.nome = nome.trim();
    }

    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento == null ? "" : documento.trim(); }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone == null ? "" : telefone.trim(); }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }

    public void setSenha(String senha) {
        if (senha == null || senha.isBlank()) throw new IllegalArgumentException("Senha é obrigatória.");
        this.senha = senha;
    }

    public PerfilUsuario getPerfil() { return perfil; }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Usuario && Objects.equals(id, ((Usuario) obj).id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "[" + perfil.getDescricao() + "] " + nome + " (" + email + ")";
    }
}