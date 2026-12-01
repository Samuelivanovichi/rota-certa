package com.rotacerta.algorithm;

import com.rotacerta.exception.RotaException;
import com.rotacerta.model.Aresta;
import com.rotacerta.model.PontoMapa;

import java.util.ArrayList;

// Grafo com as ruas de Vitoria da Conquista guardado em ArrayList
public class GrafoConquista {

    private static final double RAIO_TERRA_KM = 6371.0;
    // Multiplicador para simular curvas e retornos sobre a distancia em linha reta
    public static final double FATOR_VIARIO = 1.18;

    private ArrayList<PontoMapa> pontos = new ArrayList<>();
    // Vetor auxiliar para achar rapidamente um ponto pelo id sem precisar varrer a lista toda vez
    private PontoMapa[] indiceRapido = new PontoMapa[20000];
    private int maiorId = 0;

    public void adicionarPonto(PontoMapa ponto) {
        if (ponto == null) {
            throw new IllegalArgumentException("O ponto nao pode ser nulo.");
        }

        PontoMapa existente = getPonto(ponto.getId());
        if (existente != null) {
            existente.setNome(ponto.getNome());
            existente.setBairro(ponto.getBairro());
            existente.setCep(ponto.getCep());
            return;
        }

        pontos.add(ponto);
        if (ponto.getId() >= 0 && ponto.getId() < indiceRapido.length) {
            indiceRapido[ponto.getId()] = ponto;
        }
        if (ponto.getId() > maiorId) {
            maiorId = ponto.getId();
        }
    }

    public void adicionarArestaBidirecional(int idOrigem, int idDestino, String nomeVia) {
        PontoMapa origem = getPontoObrigatorio(idOrigem);
        PontoMapa destino = getPontoObrigatorio(idDestino);
        double distancia = calcularHaversineKm(origem, destino) * FATOR_VIARIO;
        double[] linha = {origem.getLat(), origem.getLon(), destino.getLat(), destino.getLon()};
        adicionarArestaBidirecional(idOrigem, idDestino, distancia, nomeVia, 3, linha);
    }

    public void adicionarArestaBidirecional(int idOrigem, int idDestino, double distanciaViariaKm,
                                            String nomeVia, int nivelVia, double[] geometriaIda) {
        PontoMapa origem = getPontoObrigatorio(idOrigem);
        PontoMapa destino = getPontoObrigatorio(idDestino);

        double[] ida = geometriaIda == null ? new double[0] : geometriaIda;
        double[] volta = inverterGeometria(ida);

        // Como as ruas funcionam nos dois sentidos no nosso grafo, adiciona ida e volta
        origem.adicionarRua(new Aresta(destino, distanciaViariaKm, nomeVia, nivelVia, ida));
        destino.adicionarRua(new Aresta(origem, distanciaViariaKm, nomeVia, nivelVia, volta));
    }

    private double[] inverterGeometria(double[] geom) {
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

    // Formula de Haversine para calcular a distancia em km entre dois pontos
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

    public PontoMapa getPonto(int id) {
        if (id >= 0 && id < indiceRapido.length) {
            return indiceRapido[id];
        }
        for (PontoMapa p : pontos) {
            if (p.getId() == id) {
                return p;
            }
        }
        return null;
    }

    public PontoMapa getPontoObrigatorio(int id) {
        PontoMapa p = getPonto(id);
        if (p == null) {
            throw new RotaException("Ponto nao encontrado no mapa: " + id);
        }
        return p;
    }

    public ArrayList<PontoMapa> getPontos() {
        return new ArrayList<>(pontos);
    }

    public int getMaiorId() {
        return maiorId;
    }

    public ArrayList<Aresta> getAdjacencias(int pontoId) {
        PontoMapa p = getPonto(pontoId);
        if (p == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(p.getRuas());
    }

    public Aresta buscarMenorArestaEntre(int origemId, int destinoId) {
        Aresta melhor = null;
        for (Aresta a : getAdjacencias(origemId)) {
            if (a.getDestinoId() == destinoId) {
                if (melhor == null || a.getDistanciaKm() < melhor.getDistanciaKm()) {
                    melhor = a;
                }
            }
        }
        return melhor;
    }

    public int getQuantidadePontos() {
        return pontos.size();
    }

    // Busca em largura (BFS) usando ArrayList para conferir se todos os pontos estao conectados
    public boolean isConexo() {
        if (pontos.isEmpty()) {
            return true;
        }
        boolean[] visitados = new boolean[maiorId + 1];
        ArrayList<PontoMapa> fila = new ArrayList<>();

        PontoMapa primeiro = pontos.get(0);
        visitados[primeiro.getId()] = true;
        fila.add(primeiro);

        int indice = 0;
        while (indice < fila.size()) {
            PontoMapa atual = fila.get(indice);
            indice++;

            for (Aresta rua : atual.getRuas()) {
                PontoMapa vizinho = rua.getDestino();
                if (!visitados[vizinho.getId()]) {
                    visitados[vizinho.getId()] = true;
                    fila.add(vizinho);
                }
            }
        }
        return fila.size() == pontos.size();
    }
}
