package com.rotacerta.model;

import java.util.Objects;

/**
 * Representa um vértice (nó geográfico ou endereço) no grafo viário de Vitória da Conquista - BA.
 */
public class PontoMapa {
    private final int id;
    private final String nome;
    private final String bairro;
    private final double lat;
    private final double lon;
    private final String cep;

    public PontoMapa(int id, String nome, String bairro, double lat, double lon) {
        this(id, nome, bairro, lat, lon, "45000-000");
    }

    public PontoMapa(int id, String nome, String bairro, double lat, double lon, String cep) {
        this.id = id;
        this.nome = Objects.requireNonNull(nome, "Nome do ponto não pode ser nulo");
        this.bairro = Objects.requireNonNull(bairro, "Bairro do ponto não pode ser nulo");
        this.lat = lat;
        this.lon = lon;
        this.cep = (cep == null || cep.isBlank()) ? "45000-000" : cep.trim();
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getBairro() {
        return bairro;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PontoMapa pontoMapa)) return false;
        return id == pontoMapa.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        if (nome.equalsIgnoreCase(bairro)) {
            return nome + " (CEP " + cep + ")";
        }
        return nome + " — " + bairro + " (" + cep + ")";
    }
}
