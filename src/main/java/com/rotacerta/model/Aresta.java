package com.rotacerta.model;

// Ligacao (rua) de um ponto para outro no mapa
public class Aresta {
    private static final double[] GEOMETRIA_VAZIA = new double[0];

    private PontoMapa destino;
    private double distanciaKm;
    private String nomeVia;
    private int nivelVia;
    private double[] geometriaLatLon;

    public Aresta(PontoMapa destino, double distanciaKm, String nomeVia) {
        this(destino, distanciaKm, nomeVia, 3, GEOMETRIA_VAZIA);
    }

    public Aresta(PontoMapa destino, double distanciaKm, String nomeVia, int nivelVia, double[] geometriaLatLon) {
        if (destino == null) {
            throw new IllegalArgumentException("O destino da rua nao pode ser nulo.");
        }
        if (distanciaKm < 0) {
            throw new IllegalArgumentException("A distancia da rua nao pode ser negativa: " + distanciaKm);
        }
        if (nomeVia == null) {
            throw new IllegalArgumentException("O nome da via nao pode ser nulo.");
        }
        this.destino = destino;
        this.distanciaKm = distanciaKm;
        this.nomeVia = nomeVia;
        this.nivelVia = Math.max(1, Math.min(5, nivelVia));
        this.geometriaLatLon = geometriaLatLon == null ? GEOMETRIA_VAZIA : geometriaLatLon;
    }

    public PontoMapa getDestino() {
        return destino;
    }

    public int getDestinoId() {
        return destino.getId();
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
        return String.format("%s -> no %d (%.2f km)", nomeVia, destino.getId(), distanciaKm);
    }
}
