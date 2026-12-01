package com.rotacerta.model;

/**
 * Representa um ponto (nó) no mapa de Vitória da Conquista.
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
        if (nome == null) {
            throw new IllegalArgumentException("O nome do ponto não pode ser nulo.");
        }
        if (bairro == null) {
            throw new IllegalArgumentException("O bairro do ponto não pode ser nulo.");
        }
        this.id = id;
        this.nome = nome;
        this.bairro = bairro;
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
