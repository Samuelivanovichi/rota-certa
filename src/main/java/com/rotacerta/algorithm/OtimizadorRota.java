package com.rotacerta.algorithm;

import com.rotacerta.algorithm.AlgoritmoAStar.ResultadoCaminho;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.RotaEntregador;

import java.util.ArrayList;
import java.util.List;

// Organiza a ordem das entregas indo sempre na mais perto e ajustando trocas de caminho
public class OtimizadorRota {

    private static final double MARGEM = 0.0001;
    private AlgoritmoAStar aStar;

    public OtimizadorRota(GrafoConquista grafo) {
        this.aStar = new AlgoritmoAStar(grafo);
    }

    public RotaEntregador otimizar(Empresa empresa, Entregador entregador,
                                   List<Encomenda> encomendas, List<Cliente> clientes,
                                   double precoCombustivelPorLitro) {
        if (empresa == null || entregador == null || encomendas == null || clientes == null) {
            throw new IllegalArgumentException("Faltam dados para calcular a rota.");
        }

        if (encomendas.isEmpty()) {
            ArrayList<PontoMapa> somenteLoja = new ArrayList<>();
            somenteLoja.add(empresa.getPontoBase());
            return new RotaEntregador(entregador, empresa, new ArrayList<>(), somenteLoja, 0.0, 0.0, 0.0, 0.0);
        }

        int k = encomendas.size();
        int totalPontos = k + 1;
        PontoMapa[] pontos = new PontoMapa[totalPontos];
        pontos[0] = empresa.getPontoBase();

        for (int i = 0; i < k; i++) {
            Encomenda enc = encomendas.get(i);
            Cliente cli = buscarClientePorId(clientes, enc.getClienteId());
            if (cli == null) {
                throw new IllegalArgumentException("Cliente nao encontrado para encomenda " + enc.getCodigoEntrega());
            }
            pontos[i + 1] = cli.getPontoEndereco();
        }

        // Calcula uma tabela com as menores distancias reais entre loja e entregas usando A*
        ResultadoCaminho[][] matrizCaminhos = new ResultadoCaminho[totalPontos][totalPontos];
        double[][] matrizDist = new double[totalPontos][totalPontos];

        for (int i = 0; i < totalPontos; i++) {
            ArrayList<PontoMapa> proprio = new ArrayList<>();
            proprio.add(pontos[i]);
            matrizCaminhos[i][i] = new ResultadoCaminho(proprio, 0.0);
            matrizDist[i][i] = 0.0;

            for (int j = i + 1; j < totalPontos; j++) {
                ResultadoCaminho ida = aStar.calcularMenorCaminho(pontos[i], pontos[j]);
                matrizCaminhos[i][j] = ida;
                matrizDist[i][j] = ida.getDistanciaKm();

                ArrayList<PontoMapa> voltaNos = new ArrayList<>();
                ArrayList<PontoMapa> nosIda = ida.getNos();
                for (int x = nosIda.size() - 1; x >= 0; x--) {
                    voltaNos.add(nosIda.get(x));
                }
                matrizCaminhos[j][i] = new ResultadoCaminho(voltaNos, ida.getDistanciaKm());
                matrizDist[j][i] = ida.getDistanciaKm();
            }
        }

        // Distancia sem otimizar (na ordem de cadastro) para comparar a economia
        int[] ordemOriginal = new int[k + 2];
        ordemOriginal[0] = 0;
        for (int i = 1; i <= k; i++) {
            ordemOriginal[i] = i;
        }
        ordemOriginal[k + 1] = 0;
        double distanciaBruta = somarDistancia(ordemOriginal, matrizDist);

        // Escolhe sempre a proxima entrega mais perto e depois ajusta cruzamentos
        int[] ordemOtimizada = escolherVizinhoMaisProximo(k, matrizDist);
        ajustarCruzamentos(ordemOtimizada, matrizDist);

        double distanciaFinal = somarDistancia(ordemOtimizada, matrizDist);
        if (distanciaBruta + MARGEM < distanciaFinal) {
            ordemOtimizada = ordemOriginal;
            distanciaFinal = distanciaBruta;
        }

        ArrayList<Encomenda> encomendasOrdenadas = new ArrayList<>();
        ArrayList<PontoMapa> caminhoCompleto = new ArrayList<>();

        for (int i = 0; i < ordemOtimizada.length - 1; i++) {
            int de = ordemOtimizada[i];
            int para = ordemOtimizada[i + 1];

            if (para != 0) {
                encomendasOrdenadas.add(encomendas.get(para - 1));
            }

            ArrayList<PontoMapa> trecho = matrizCaminhos[de][para].getNos();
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

    private Cliente buscarClientePorId(List<Cliente> clientes, String id) {
        for (Cliente c : clientes) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    private int[] escolherVizinhoMaisProximo(int k, double[][] dist) {
        int[] ordem = new int[k + 2];
        boolean[] visitado = new boolean[k + 1];
        ordem[0] = 0;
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
            ordem[passo] = escolhido;
            visitado[escolhido] = true;
            atual = escolhido;
        }
        ordem[k + 1] = 0;
        return ordem;
    }

    // Tenta inverter pares de trechos para diminuir a distancia total da volta
    private void ajustarCruzamentos(int[] ordem, double[][] dist) {
        int n = ordem.length;
        if (n <= 4) {
            return;
        }
        boolean melhorou = true;
        while (melhorou) {
            melhorou = false;
            for (int i = 1; i < n - 2; i++) {
                for (int j = i + 1; j < n - 1; j++) {
                    double antes = dist[ordem[i - 1]][ordem[i]] + dist[ordem[j]][ordem[j + 1]];
                    double depois = dist[ordem[i - 1]][ordem[j]] + dist[ordem[i]][ordem[j + 1]];
                    if (depois + MARGEM < antes) {
                        inverterTrecho(ordem, i, j);
                        melhorou = true;
                    }
                }
            }
        }
    }

    private void inverterTrecho(int[] vetor, int inicio, int fim) {
        while (inicio < fim) {
            int aux = vetor[inicio];
            vetor[inicio] = vetor[fim];
            vetor[fim] = aux;
            inicio++;
            fim--;
        }
    }

    private double somarDistancia(int[] ordem, double[][] dist) {
        double soma = 0.0;
        for (int i = 0; i < ordem.length - 1; i++) {
            soma += dist[ordem[i]][ordem[i + 1]];
        }
        return soma;
    }
}
