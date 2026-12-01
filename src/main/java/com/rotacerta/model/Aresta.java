package com.rotacerta.model;

/**
 * Representa uma ligação (rua) entre dois pontos no grafo da cidade.
 */
public class Aresta {
    private static final double[] GEOMETRIA_VAZIA = new double[0];

    private final int destinoId;
    private final double distanciaKm;
    private final String nomeVia;
    private final int nivelVia;
    private final double[] geometriaLatLon;

    public Aresta(int destinoId, double distanciaKm, String nomeVia) {
        this(destinoId, distanciaKm, nomeVia, 3, GEOMETRIA_VAZIA);
    }

    public Aresta(int destinoId, double distanciaKm, String nomeVia, int nivelVia, double[] geometriaLatLon) {
        if (distanciaKm < 0) {
            throw new IllegalArgumentException("A distância da rua não pode ser negativa: " + distanciaKm);
        }
        if (nomeVia == null) {
            throw new IllegalArgumentException("O nome da via não pode ser nulo.");
        }
        this.destinoId = destinoId;
        this.distanciaKm = distanciaKm;
        this.nomeVia = nomeVia;
        this.nivelVia = Math.max(1, Math.min(5, nivelVia));
        this.geometriaLatLon = geometriaLatLon == null ? GEOMETRIA_VAZIA : geometriaLatLon;
    }

    public int getDestinoId() {
        return destinoId;
    }

    public double getDistanciaKm() {
        return distanciaKm;
    }

    public String getNomeVia() {
        return nomeVia;
    }

    public int getNivelVia() {
        return nivelVia;
    }

    public double[] getGeometriaLatLon() {
        return geometriaLatLon;
    }

    @Override
    public String toString() {
        return String.format("%s -> nó %d (%.2f km)", nomeVia, destinoId, distanciaKm);
    }
}
