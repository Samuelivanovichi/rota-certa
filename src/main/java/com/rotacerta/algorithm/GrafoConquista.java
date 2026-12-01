package com.rotacerta.algorithm;

import com.rotacerta.model.Aresta;
import com.rotacerta.model.PontoMapa;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

/**
 * Grafo das ruas de Vitória da Conquista usando lista de adjacência.
 * Cada ponto tem uma lista com as ruas que saem dele para os pontos vizinhos.
 */
public class GrafoConquista {

    private static final double RAIO_TERRA_KM = 6371.0;
    // Fator para aproximar curvas e retornos em cima da distância em linha reta
    public static final double FATOR_VIARIO = 1.18;

    private final Map<Integer, PontoMapa> pontos = new LinkedHashMap<>();
    private final Map<Integer, List<Aresta>> adjacencias = new LinkedHashMap<>();

    public void adicionarPonto(PontoMapa ponto) {
        if (ponto == null) {
            throw new IllegalArgumentException("O ponto do mapa não pode ser nulo.");
        }
        pontos.put(ponto.getId(), ponto);
        if (!adjacencias.containsKey(ponto.getId())) {
            adjacencias.put(ponto.getId(), new ArrayList<>());
        }
    }

    public void adicionarArestaBidirecional(int idOrigem, int idDestino, String nomeVia) {
        PontoMapa origem = pontos.get(idOrigem);
        PontoMapa destino = pontos.get(idDestino);
        if (origem == null || destino == null) {
            throw new IllegalArgumentException("Pontos não existem no grafo: " + idOrigem + " e " + idDestino);
        }
        double distancia = calcularHaversineKm(origem, destino) * FATOR_VIARIO;
        double[] linha = {origem.getLat(), origem.getLon(), destino.getLat(), destino.getLon()};
        adicionarArestaBidirecional(idOrigem, idDestino, distancia, nomeVia, 3, linha);
    }

    public void adicionarArestaBidirecional(
            int idOrigem,
            int idDestino,
            double distanciaViariaKm,
            String nomeVia,
            int nivelVia,
            double[] geometriaIda) {
        if (!pontos.containsKey(idOrigem) || !pontos.containsKey(idDestino)) {
            throw new IllegalArgumentException("Pontos não existem no grafo: " + idOrigem + " e " + idDestino);
        }
        double[] ida = geometriaIda == null ? new double[0] : geometriaIda;
        double[] volta = inverterGeometria(ida);

        adjacencias.get(idOrigem).add(new Aresta(idDestino, distanciaViariaKm, nomeVia, nivelVia, ida));
        adjacencias.get(idDestino).add(new Aresta(idOrigem, distanciaViariaKm, nomeVia, nivelVia, volta));
    }

    private static double[] inverterGeometria(double[] geom) {
        if (geom.length < 2) {
            return geom;
        }
        double[] invertida = new double[geom.length];
        for (int i = 0; i < geom.length; i += 2) {
            int j = geom.length - 2 - i;
            invertida[i] = geom[j];
            invertida[i + 1] = geom[j + 1];
        }
        return invertida;
    }

    // Fórmula de Haversine para distância em km entre duas coordenadas (lat, lon)
    public static double calcularHaversineKm(PontoMapa a, PontoMapa b) {
        double dLat = Math.toRadians(b.getLat() - a.getLat());
        double dLon = Math.toRadians(b.getLon() - a.getLon());
        double lat1 = Math.toRadians(a.getLat());
        double lat2 = Math.toRadians(b.getLat());

        double h = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);
        double c = 2.0 * Math.atan2(Math.sqrt(h), Math.sqrt(1.0 - h));
        return RAIO_TERRA_KM * c;
    }

    public Optional<PontoMapa> getPonto(int id) {
        return Optional.ofNullable(pontos.get(id));
    }

    public PontoMapa getPontoObrigatorio(int id) {
        PontoMapa p = pontos.get(id);
        if (p == null) {
            throw new IllegalArgumentException("Ponto não encontrado: " + id);
        }
        return p;
    }

    public Collection<PontoMapa> getPontos() {
        return Collections.unmodifiableCollection(pontos.values());
    }

    public List<Aresta> getAdjacencias(int pontoId) {
        List<Aresta> lista = adjacencias.get(pontoId);
        if (lista == null) {
            return List.of();
        }
        return Collections.unmodifiableList(lista);
    }

    public Optional<Aresta> buscarMenorArestaEntre(int origemId, int destinoId) {
        Aresta melhor = null;
        for (Aresta a : getAdjacencias(origemId)) {
            if (a.getDestinoId() == destinoId) {
                if (melhor == null || a.getDistanciaKm() < melhor.getDistanciaKm()) {
                    melhor = a;
                }
            }
        }
        return Optional.ofNullable(melhor);
    }

    public Map<Integer, List<Aresta>> getMapaAdjacencias() {
        return Collections.unmodifiableMap(adjacencias);
    }

    public int getQuantidadePontos() {
        return pontos.size();
    }

    // Usa BFS simples para confirmar que dá para chegar em qualquer ponto do mapa a partir de outro
    public boolean isConexo() {
        if (pontos.isEmpty()) {
            return true;
        }
        Integer primeiro = pontos.keySet().iterator().next();
        Set<Integer> visitados = new LinkedHashSet<>();
        Queue<Integer> fila = new LinkedList<>();
        visitados.add(primeiro);
        fila.add(primeiro);

        while (!fila.isEmpty()) {
            int atual = fila.poll();
            for (Aresta a : getAdjacencias(atual)) {
                if (!visitados.contains(a.getDestinoId())) {
                    visitados.add(a.getDestinoId());
                    fila.add(a.getDestinoId());
                }
            }
        }
        return visitados.size() == pontos.size();
    }
}
