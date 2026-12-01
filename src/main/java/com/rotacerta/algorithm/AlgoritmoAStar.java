package com.rotacerta.algorithm;

import com.rotacerta.exception.RotaException;
import com.rotacerta.model.Aresta;
import com.rotacerta.model.PontoMapa;

import java.util.ArrayList;

// Algoritmo A* simples usando ArrayList para achar o menor caminho entre dois pontos do mapa
public class AlgoritmoAStar {

    private GrafoConquista grafo;

    public AlgoritmoAStar(GrafoConquista grafo) {
        if (grafo == null) {
            throw new IllegalArgumentException("Grafo nao pode ser nulo.");
        }
        this.grafo = grafo;
    }

    public static class ResultadoCaminho {
        private ArrayList<PontoMapa> nos;
        private double distanciaKm;

        public ResultadoCaminho(ArrayList<PontoMapa> nos, double distanciaKm) {
            this.nos = new ArrayList<>(nos);
            this.distanciaKm = distanciaKm;
        }

        public ArrayList<PontoMapa> getNos() {
            return nos;
        }

        public double getDistanciaKm() {
            return distanciaKm;
        }
    }

    private static class NoCaminho {
        PontoMapa ponto;
        double custoG;
        double custoTotalF;
        NoCaminho anterior;

        NoCaminho(PontoMapa ponto, double custoG, double custoTotalF, NoCaminho anterior) {
            this.ponto = ponto;
            this.custoG = custoG;
            this.custoTotalF = custoTotalF;
            this.anterior = anterior;
        }
    }

    public ResultadoCaminho calcularMenorCaminho(PontoMapa origem, PontoMapa destino) {
        if (origem == null || destino == null) {
            throw new IllegalArgumentException("Origem e destino sao obrigatorios.");
        }
        return calcularMenorCaminho(origem.getId(), destino.getId());
    }

    public ResultadoCaminho calcularMenorCaminho(int origemId, int destinoId) {
        PontoMapa origem = grafo.getPontoObrigatorio(origemId);
        PontoMapa destino = grafo.getPontoObrigatorio(destinoId);

        if (origemId == destinoId) {
            ArrayList<PontoMapa> unico = new ArrayList<>();
            unico.add(origem);
            return new ResultadoCaminho(unico, 0.0);
        }

        int tamanho = grafo.getMaiorId() + 1;
        boolean[] visitados = new boolean[tamanho];
        double[] menorCusto = new double[tamanho];
        for (int i = 0; i < tamanho; i++) {
            menorCusto[i] = Double.MAX_VALUE;
        }

        ArrayList<NoCaminho> abertos = new ArrayList<>();
        menorCusto[origemId] = 0.0;
        double distanciaInicial = GrafoConquista.calcularHaversineKm(origem, destino);
        abertos.add(new NoCaminho(origem, 0.0, distanciaInicial, null));

        while (!abertos.isEmpty()) {
            // Procura na lista qual caminho tem o menor f(n) = g(n) + h(n)
            int melhorPos = 0;
            for (int i = 1; i < abertos.size(); i++) {
                if (abertos.get(i).custoTotalF < abertos.get(melhorPos).custoTotalF) {
                    melhorPos = i;
                }
            }

            NoCaminho atual = abertos.remove(melhorPos);
            int atualId = atual.ponto.getId();

            if (visitados[atualId]) {
                continue;
            }
            visitados[atualId] = true;

            // Quando chega no destino, volta pelos ponteiros "anterior" para montar a rota
            if (atualId == destinoId) {
                ArrayList<PontoMapa> caminho = montarCaminho(atual);
                return new ResultadoCaminho(caminho, atual.custoG);
            }

            for (Aresta rua : atual.ponto.getRuas()) {
                PontoMapa vizinho = rua.getDestino();
                int vizinhoId = vizinho.getId();

                if (visitados[vizinhoId]) {
                    continue;
                }

                double novoCustoG = atual.custoG + rua.getDistanciaKm();
                if (novoCustoG < menorCusto[vizinhoId]) {
                    menorCusto[vizinhoId] = novoCustoG;
                    double heuristica = GrafoConquista.calcularHaversineKm(vizinho, destino);
                    abertos.add(new NoCaminho(vizinho, novoCustoG, novoCustoG + heuristica, atual));
                }
            }
        }

        throw new RotaException("Nao foi possivel encontrar caminho de "
                + origem.getNome() + " ate " + destino.getNome());
    }

    private ArrayList<PontoMapa> montarCaminho(NoCaminho destino) {
        ArrayList<PontoMapa> caminhoInvertido = new ArrayList<>();
        NoCaminho cursor = destino;
        while (cursor != null) {
            caminhoInvertido.add(cursor.ponto);
            cursor = cursor.anterior;
        }

        ArrayList<PontoMapa> caminhoCorreto = new ArrayList<>();
        for (int i = caminhoInvertido.size() - 1; i >= 0; i--) {
            caminhoCorreto.add(caminhoInvertido.get(i));
        }
        return caminhoCorreto;
    }
}
