package com.rotacerta.algorithm;

import com.rotacerta.algorithm.AlgoritmoAStar.ResultadoCaminho;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.RotaEntregador;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Resolve o percurso de entrega para um entregador (TSP):
 * 1) Monta a matriz de distâncias reais pelas ruas usando o A*;
 * 2) Define a ordem inicial pelo Vizinho Mais Próximo saindo da loja;
 * 3) Aplica melhoria local 2-Opt para tirar cruzamentos antes de voltar para a base.
 */
public class OtimizadorRota {

    private static final double EPSILON = 1e-6;
    private final AlgoritmoAStar aStar;

    public OtimizadorRota(GrafoConquista grafo) {
        this.aStar = new AlgoritmoAStar(grafo);
    }

    public RotaEntregador otimizar(
            Empresa empresa,
            Entregador entregador,
            List<Encomenda> encomendas,
            Map<String, Cliente> clientesPorId,
            double precoCombustivelPorLitro) {
        if (empresa == null || entregador == null || encomendas == null || clientesPorId == null) {
            throw new IllegalArgumentException("Dados obrigatórios para calcular rota estão faltando.");
        }

        if (encomendas.isEmpty()) {
            return new RotaEntregador(
                    entregador, empresa, List.of(), List.of(empresa.getPontoBase()),
                    0.0, 0.0, 0.0, 0.0);
        }

        int k = encomendas.size();
        int totalPontos = k + 1;
        PontoMapa[] pontos = new PontoMapa[totalPontos];
        pontos[0] = empresa.getPontoBase();

        for (int i = 0; i < k; i++) {
            Encomenda enc = encomendas.get(i);
            Cliente cli = clientesPorId.get(enc.getClienteId());
            if (cli == null) {
                throw new IllegalArgumentException("Cliente não encontrado para encomenda " + enc.getCodigoEntrega());
            }
            pontos[i + 1] = cli.getPontoEndereco();
        }

        // Calcula o menor caminho real entre cada par de pontos (aproveita que as ruas são mão dupla)
        ResultadoCaminho[][] matrizCaminhos = new ResultadoCaminho[totalPontos][totalPontos];
        double[][] matrizDist = new double[totalPontos][totalPontos];

        for (int i = 0; i < totalPontos; i++) {
            matrizCaminhos[i][i] = new ResultadoCaminho(List.of(pontos[i]), 0.0);
            matrizDist[i][i] = 0.0;
            for (int j = i + 1; j < totalPontos; j++) {
                ResultadoCaminho ida = aStar.calcularMenorCaminho(pontos[i], pontos[j]);
                matrizCaminhos[i][j] = ida;
                matrizDist[i][j] = ida.getDistanciaKm();

                List<PontoMapa> voltaNos = new ArrayList<>(ida.getNos());
                Collections.reverse(voltaNos);
                matrizCaminhos[j][i] = new ResultadoCaminho(voltaNos, ida.getDistanciaKm());
                matrizDist[j][i] = ida.getDistanciaKm();
            }
        }

        // Calcula quanto daria se fosse na ordem original de cadastro (para comparar depois)
        int[] ordemBruta = new int[k + 2];
        ordemBruta[0] = 0;
        for (int i = 1; i <= k; i++) {
            ordemBruta[i] = i;
        }
        ordemBruta[k + 1] = 0;
        double distanciaBruta = somarDistanciaTour(ordemBruta, matrizDist);

        // Passo 1: Vizinho Mais Próximo (O(k^2))
        int[] ordemOtimizada = vizinhoMaisProximo(k, matrizDist);

        // Passo 2: Refinamento 2-Opt para eliminar cruzamentos na rota
        aplicar2Opt(ordemOtimizada, matrizDist);

        double distanciaFinal = somarDistanciaTour(ordemOtimizada, matrizDist);
        if (distanciaBruta + EPSILON < distanciaFinal) {
            ordemOtimizada = ordemBruta;
            distanciaFinal = distanciaBruta;
        }

        List<Encomenda> encomendasOrdenadas = new ArrayList<>();
        List<PontoMapa> caminhoCompleto = new ArrayList<>();

        for (int i = 0; i < ordemOtimizada.length - 1; i++) {
            int de = ordemOtimizada[i];
            int para = ordemOtimizada[i + 1];

            if (para != 0) {
                encomendasOrdenadas.add(encomendas.get(para - 1));
            }

            List<PontoMapa> trecho = matrizCaminhos[de][para].getNos();
            for (PontoMapa no : trecho) {
                if (caminhoCompleto.isEmpty() || !caminhoCompleto.get(caminhoCompleto.size() - 1).equals(no)) {
                    caminhoCompleto.add(no);
                }
            }
        }

        double tempoMin = entregador.getVeiculo().calcularTempoEstimadoMin(distanciaFinal);
        double custoCombustivel = entregador.calcularCustoCombustivel(distanciaFinal, precoCombustivelPorLitro);

        return new RotaEntregador(
                entregador, empresa, encomendasOrdenadas, caminhoCompleto,
                distanciaFinal, tempoMin, custoCombustivel, distanciaBruta);
    }

    private int[] vizinhoMaisProximo(int k, double[][] dist) {
        int[] tour = new int[k + 2];
        boolean[] visitado = new boolean[k + 1];
        tour[0] = 0;
        visitado[0] = true;

        int atual = 0;
        for (int passo = 1; passo <= k; passo++) {
            int escolhido = -1;
            double menor = Double.MAX_VALUE;
            for (int candidato = 1; candidato <= k; candidato++) {
                if (!visitado[candidato] && dist[atual][candidato] < menor) {
                    menor = dist[atual][candidato];
                    escolhido = candidato;
                }
            }
            tour[passo] = escolhido;
            visitado[escolhido] = true;
            atual = escolhido;
        }
        tour[k + 1] = 0;
        return tour;
    }

    private void aplicar2Opt(int[] tour, double[][] dist) {
        int n = tour.length;
        if (n <= 4) {
            return;
        }
        boolean melhorou = true;
        while (melhorou) {
            melhorou = false;
            for (int i = 1; i < n - 2; i++) {
                for (int j = i + 1; j < n - 1; j++) {
                    double antes = dist[tour[i - 1]][tour[i]] + dist[tour[j]][tour[j + 1]];
                    double depois = dist[tour[i - 1]][tour[j]] + dist[tour[i]][tour[j + 1]];
                    if (depois + EPSILON < antes) {
                        inverter(tour, i, j);
                        melhorou = true;
                    }
                }
            }
        }
    }

    private void inverter(int[] tour, int inicio, int fim) {
        while (inicio < fim) {
            int aux = tour[inicio];
            tour[inicio] = tour[fim];
            tour[fim] = aux;
            inicio++;
            fim--;
        }
    }

    private double somarDistanciaTour(int[] tour, double[][] dist) {
        double soma = 0.0;
        for (int i = 0; i < tour.length - 1; i++) {
            soma += dist[tour[i]][tour[i + 1]];
        }
        return soma;
    }
}
