package com.rotacerta.model;

// Terceiro autorizado pelo cliente para receber encomendas no endereco
public class PessoaAutorizada {
    private String id, nome, parentesco, documento, telefone;

    public PessoaAutorizada(String id, String nome, String parentesco, String documento, String telefone) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome da pessoa autorizada e obrigatorio.");
        }
        this.id = id == null ? "" : id.trim();
        this.nome = nome.trim();
        this.parentesco = parentesco == null ? "" : parentesco.trim();
        this.documento = documento == null ? "" : documento.trim();
        this.telefone = telefone == null ? "" : telefone.trim();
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

    public String getParentesco() {
        return parentesco;
    }

    public void setParentesco(String parentesco) {
        this.parentesco = parentesco == null ? "" : parentesco.trim();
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

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PessoaAutorizada)) return false;
        PessoaAutorizada outra = (PessoaAutorizada) obj;
        return this.id.equals(outra.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        String rel = parentesco.isBlank() ? "" : " (" + parentesco + ")";
        String doc = documento.isBlank() ? "" : " - Doc: " + documento;
        return nome + rel + doc;
    }
}
