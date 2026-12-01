package com.rotacerta.algorithm;

import com.rotacerta.model.Aresta;
import com.rotacerta.model.PontoMapa;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Implementação do algoritmo A* para encontrar o menor caminho pelas ruas do grafo.
 * Usa f(n) = g(n) + h(n), onde g(n) é a distância real percorrida até o ponto n
 * e h(n) é a distância de Haversine até o destino (nunca superestima a distância real,
 * pois o peso das vias usa fator 1.18).
 */
public class AlgoritmoAStar {

    private final GrafoConquista grafo;

    public AlgoritmoAStar(GrafoConquista grafo) {
        if (grafo == null) {
            throw new IllegalArgumentException("Grafo não pode ser nulo.");
        }
        this.grafo = grafo;
    }

    public static class ResultadoCaminho {
        private final List<PontoMapa> nos;
        private final double distanciaKm;

        public ResultadoCaminho(List<PontoMapa> nos, double distanciaKm) {
            this.nos = new ArrayList<>(nos);
            this.distanciaKm = distanciaKm;
        }

        public List<PontoMapa> getNos() {
            return nos;
        }

        public double getDistanciaKm() {
            return distanciaKm;
        }
    }

    private static class NoFila {
        final int pontoId;
        final double fScore;

        NoFila(int pontoId, double fScore) {
            this.pontoId = pontoId;
            this.fScore = fScore;
        }
    }

    public ResultadoCaminho calcularMenorCaminho(PontoMapa origem, PontoMapa destino) {
        if (origem == null || destino == null) {
            throw new IllegalArgumentException("Origem e destino são obrigatórios.");
        }
        return calcularMenorCaminho(origem.getId(), destino.getId());
    }

    // Complexidade de pior caso O((V + E) log V) usando PriorityQueue
    public ResultadoCaminho calcularMenorCaminho(int origemId, int destinoId) {
        PontoMapa origem = grafo.getPontoObrigatorio(origemId);
        PontoMapa destino = grafo.getPontoObrigatorio(destinoId);

        if (origemId == destinoId) {
            List<PontoMapa> unico = new ArrayList<>();
            unico.add(origem);
            return new ResultadoCaminho(unico, 0.0);
        }

        PriorityQueue<NoFila> abertos = new PriorityQueue<>(new Comparator<NoFila>() {
            @Override
            public int compare(NoFila a, NoFila b) {
                int cmp = Double.compare(a.fScore, b.fScore);
                return cmp != 0 ? cmp : Integer.compare(a.pontoId, b.pontoId);
            }
        });

        Map<Integer, Double> gScore = new HashMap<>();
        Map<Integer, Integer> anterior = new HashMap<>();
        Set<Integer> fechados = new HashSet<>();

        gScore.put(origemId, 0.0);
        double hInicial = GrafoConquista.calcularHaversineKm(origem, destino);
        abertos.add(new NoFila(origemId, hInicial));

        while (!abertos.isEmpty()) {
            NoFila atual = abertos.poll();
            int atualId = atual.pontoId;

            if (fechados.contains(atualId)) {
                continue;
            }
            fechados.add(atualId);

            if (atualId == destinoId) {
                List<PontoMapa> caminho = montarCaminho(anterior, destinoId);
                return new ResultadoCaminho(caminho, gScore.get(destinoId));
            }

            double gAtual = gScore.get(atualId);
            for (Aresta aresta : grafo.getAdjacencias(atualId)) {
                int vizinhoId = aresta.getDestinoId();
                if (fechados.contains(vizinhoId)) {
                    continue;
                }

                double novoG = gAtual + aresta.getDistanciaKm();
                double melhorG = gScore.getOrDefault(vizinhoId, Double.POSITIVE_INFINITY);

                if (novoG < melhorG) {
                    anterior.put(vizinhoId, atualId);
                    gScore.put(vizinhoId, novoG);

                    PontoMapa pontoVizinho = grafo.getPontoObrigatorio(vizinhoId);
                    double heuristica = GrafoConquista.calcularHaversineKm(pontoVizinho, destino);
                    abertos.add(new NoFila(vizinhoId, novoG + heuristica));
                }
            }
        }

        throw new IllegalStateException(
                "Não foi possível encontrar caminho de " + origem.getNome() + " até " + destino.getNome());
    }

    private List<PontoMapa> montarCaminho(Map<Integer, Integer> anterior, int destinoId) {
        List<PontoMapa> caminho = new ArrayList<>();
        Integer cursor = destinoId;
        while (cursor != null) {
            caminho.add(grafo.getPontoObrigatorio(cursor));
            cursor = anterior.get(cursor);
        }
        Collections.reverse(caminho);
        return caminho;
    }
}
