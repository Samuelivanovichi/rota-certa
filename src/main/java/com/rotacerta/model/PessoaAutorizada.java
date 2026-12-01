package com.rotacerta.model;

import java.io.Serializable;

// Terceiro autorizado pelo cliente para receber encomendas
public class PessoaAutorizada implements Serializable {
    private static final long serialVersionUID = 1L;
    private String id, nome, parentesco, documento, telefone;

    public PessoaAutorizada(String id, String nome, String parentesco, String documento, String telefone) {
        if (nome == null || nome.isBlank()) throw new IllegalArgumentException("Nome é obrigatório.");
        this.id = id;
        this.nome = nome.trim();
        this.parentesco = parentesco == null ? "" : parentesco.trim();
        this.documento = documento == null ? "" : documento.trim();
        this.telefone = telefone == null ? "" : telefone.trim();
    }

    public String getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome.trim(); }
    public String getParentesco() { return parentesco; }
    public void setParentesco(String parentesco) { this.parentesco = parentesco == null ? "" : parentesco.trim(); }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento == null ? "" : documento.trim(); }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone == null ? "" : telefone.trim(); }

    @Override
    public String toString() {
        String rel = parentesco.isBlank() ? "" : " (" + parentesco + ")";
        String doc = documento.isBlank() ? "" : " - Doc: " + documento;
        return nome + rel + doc;
    }
}
