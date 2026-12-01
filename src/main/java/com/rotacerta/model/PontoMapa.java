package com.rotacerta.model;

import java.util.ArrayList;

// Ponto do mapa com coordenada, bairro, cep e lista de ruas ligadas a ele
public class PontoMapa {
    private int id;
    private String nome, bairro, cep;
    private double lat, lon;
    private ArrayList<Aresta> ruas;

    public PontoMapa(int id, String nome, String bairro, double lat, double lon) {
        this(id, nome, bairro, lat, lon, "45000-000");
    }

    public PontoMapa(int id, String nome, String bairro, double lat, double lon, String cep) {
        if (nome == null) {
            throw new IllegalArgumentException("O nome do ponto nao pode ser nulo.");
        }
        if (bairro == null) {
            throw new IllegalArgumentException("O bairro do ponto nao pode ser nulo.");
        }
        this.id = id;
        this.nome = nome;
        this.bairro = bairro;
        this.lat = lat;
        this.lon = lon;
        this.cep = (cep == null || cep.isBlank()) ? "45000-000" : cep.trim();
        this.ruas = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome != null) {
            this.nome = nome;
        }
    }

    public String getBairro() {
        return bairro;
    }

    public void setBairro(String bairro) {
        if (bairro != null) {
            this.bairro = bairro;
        }
    }

    public double getLat() {
        return lat;
    }

    public double getLon() {
        return lon;
    }

    public String getCep() {
        return cep;
    }

    public void setCep(String cep) {
        if (cep != null && !cep.isBlank()) {
            this.cep = cep.trim();
        }
    }

    public ArrayList<Aresta> getRuas() {
        return ruas;
    }

    public void adicionarRua(Aresta rua) {
        if (rua != null) {
            ruas.add(rua);
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof PontoMapa)) {
            return false;
        }
        PontoMapa outro = (PontoMapa) obj;
        return this.id == outro.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        if (nome.equalsIgnoreCase(bairro)) {
            return nome + " (CEP " + cep + ")";
        }
        return nome + " - " + bairro + " (" + cep + ")";
    }
}
