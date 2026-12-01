package com.rotacerta.model;

import java.util.Objects;

/**
 * Representa uma aresta direcionada ponderada na lista de adjacência do grafo viário.
 * Armazena também o nível hierárquico da via (1=rodovia .. 5=residencial) e a polilinha
 * real georreferenciada (lat/lon intercalados) para traçado fiel às curvas das ruas.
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
            throw new IllegalArgumentException("Distância da aresta não pode ser negativa: " + distanciaKm);
        }
        this.destinoId = destinoId;
        this.distanciaKm = distanciaKm;
        this.nomeVia = Objects.requireNonNull(nomeVia, "Nome da via não pode ser nulo");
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

    /**
     * Sequência compacta [lat0, lon0, lat1, lon1, ...] representando o traçado real da via
     * no sentido origem -> destino.
     */
    public double[] getGeometriaLatLon() {
        return geometriaLatLon;
    }

    @Override
    public String toString() {
        return String.format("%s -> nó %d (%.2f km)", nomeVia, destinoId, distanciaKm);
    }
}
