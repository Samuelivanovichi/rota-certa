package com.rotacerta.algorithm;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Divide as entregas confirmadas entre vários entregadores disponíveis (CVRP).
 * Usa o Sweep Algorithm (varredura angular em volta da loja) para agrupar entregas próximas
 * sem exceder a capacidade de cada veículo, e chama o OtimizadorRota para cada grupo.
 */
public class RoteirizadorMultiEntregador {

    private final OtimizadorRota otimizadorRota;

    public RoteirizadorMultiEntregador(GrafoConquista grafo) {
        this.otimizadorRota = new OtimizadorRota(grafo);
    }

    public static class ResultadoRoteirizacao {
        private final List<RotaEntregador> rotas;
        private final List<Encomenda> encomendasExcedentes;
        private final int totalConfirmadasConsideradas;

        public ResultadoRoteirizacao(
                List<RotaEntregador> rotas,
                List<Encomenda> encomendasExcedentes,
                int totalConfirmadasConsideradas) {
            this.rotas = Collections.unmodifiableList(new ArrayList<>(rotas));
            this.encomendasExcedentes = Collections.unmodifiableList(new ArrayList<>(encomendasExcedentes));
            this.totalConfirmadasConsideradas = totalConfirmadasConsideradas;
        }

        public List<RotaEntregador> getRotas() {
            return rotas;
        }

        public List<Encomenda> getEncomendasExcedentes() {
            return encomendasExcedentes;
        }

        public int getTotalConfirmadasConsideradas() {
            return totalConfirmadasConsideradas;
        }

        public boolean possuiExcedentes() {
            return !encomendasExcedentes.isEmpty();
        }

        public double getDistanciaTotalFrotaKm() {
            double total = 0.0;
            for (RotaEntregador r : rotas) {
                total += r.getDistanciaTotalKm();
            }
            return total;
        }

        public double getCustoTotalCombustivel() {
            double total = 0.0;
            for (RotaEntregador r : rotas) {
                total += r.getCustoCombustivel();
            }
            return total;
        }

        public double getDistanciaSemOtimizacaoTotalKm() {
            double total = 0.0;
            for (RotaEntregador r : rotas) {
                total += r.getDistanciaSemOtimizacaoKm();
            }
            return total;
        }

        public double getEconomiaTotalKm() {
            return Math.max(0.0, getDistanciaSemOtimizacaoTotalKm() - getDistanciaTotalFrotaKm());
        }

        public double getEconomiaTotalPercentual() {
            double bruto = getDistanciaSemOtimizacaoTotalKm();
            if (bruto <= 1e-6) {
                return 0.0;
            }
            return (getEconomiaTotalKm() / bruto) * 100.0;
        }
    }

    public ResultadoRoteirizacao calcularRotas(
            Empresa empresa,
            List<Encomenda> encomendasDaEmpresa,
            List<Entregador> entregadoresCadastrados,
            Map<String, Cliente> clientesPorId,
            double precoCombustivelPorLitro) {
        if (empresa == null || encomendasDaEmpresa == null || entregadoresCadastrados == null || clientesPorId == null) {
            throw new IllegalArgumentException("Parâmetros obrigatórios nulos no roteirizador.");
        }

        // Só entram encomendas desta empresa que já foram confirmadas pelo cliente
        List<Encomenda> confirmadas = new ArrayList<>();
        for (Encomenda e : encomendasDaEmpresa) {
            if (e.getEmpresaId().equals(empresa.getId()) && e.getStatus() == StatusEntrega.CONFIRMADA) {
                confirmadas.add(e);
            }
        }
        return calcularRotasParaLista(empresa, confirmadas, entregadoresCadastrados, clientesPorId, precoCombustivelPorLitro);
    }

    /**
     * Calcula ou recalcula rotas otimizadas sobre uma lista específica de entregas da empresa
     * usando apenas os entregadores fornecidos (usado tanto no planejamento inicial quanto ao
     * remover ou trocar entregadores durante o acompanhamento da rota).
     */
    public ResultadoRoteirizacao calcularRotasParaLista(
            Empresa empresa,
            List<Encomenda> encomendasAlvo,
            List<Entregador> entregadoresSelecionados,
            Map<String, Cliente> clientesPorId,
            double precoCombustivelPorLitro) {
        if (empresa == null || encomendasAlvo == null || entregadoresSelecionados == null || clientesPorId == null) {
            throw new IllegalArgumentException("Parâmetros obrigatórios nulos no roteirizador.");
        }

        List<Encomenda> alvosDaLoja = new ArrayList<>();
        for (Encomenda e : encomendasAlvo) {
            if (e.getEmpresaId().equals(empresa.getId())) {
                alvosDaLoja.add(e);
            }
        }
        if (alvosDaLoja.isEmpty()) {
            return new ResultadoRoteirizacao(List.of(), List.of(), 0);
        }

        // Só entram entregadores disponíveis com capacidade > 0
        List<Entregador> disponiveis = new ArrayList<>();
        for (Entregador ent : entregadoresSelecionados) {
            if (ent.isDisponivel() && ent.getCapacidadeMaxima() > 0) {
                disponiveis.add(ent);
            }
        }
        disponiveis.sort(Comparator.comparing(Entregador::getId));

        if (disponiveis.isEmpty()) {
            return new ResultadoRoteirizacao(List.of(), alvosDaLoja, alvosDaLoja.size());
        }

        // Ordena as entregas pelo ângulo polar (atan2) em torno da loja
        final PontoMapa base = empresa.getPontoBase();
        List<Encomenda> ordenadasPorAngulo = new ArrayList<>(alvosDaLoja);
        ordenadasPorAngulo.sort(new Comparator<Encomenda>() {
            @Override
            public int compare(Encomenda e1, Encomenda e2) {
                double a1 = calcularAngulo(base, clientesPorId.get(e1.getClienteId()));
                double a2 = calcularAngulo(base, clientesPorId.get(e2.getClienteId()));
                int cmp = Double.compare(a1, a2);
                if (cmp != 0) {
                    return cmp;
                }
                double d1 = GrafoConquista.calcularHaversineKm(base, clientesPorId.get(e1.getClienteId()).getPontoEndereco());
                double d2 = GrafoConquista.calcularHaversineKm(base, clientesPorId.get(e2.getClienteId()).getPontoEndereco());
                cmp = Double.compare(d1, d2);
                return cmp != 0 ? cmp : e1.getId().compareTo(e2.getId());
            }
        });

        int capacidadeTotal = 0;
        for (Entregador ent : disponiveis) {
            capacidadeTotal += ent.getCapacidadeMaxima();
        }

        int totalAlocar = Math.min(ordenadasPorAngulo.size(), capacidadeTotal);
        List<Encomenda> alocaveis = ordenadasPorAngulo.subList(0, totalAlocar);
        List<Encomenda> excedentes = totalAlocar < ordenadasPorAngulo.size()
                ? ordenadasPorAngulo.subList(totalAlocar, ordenadasPorAngulo.size())
                : List.of();

        int[] cotas = dividirCotasBalanceadas(totalAlocar, disponiveis);

        List<RotaEntregador> rotas = new ArrayList<>();
        int inicio = 0;
        for (int i = 0; i < disponiveis.size(); i++) {
            int qtd = cotas[i];
            if (qtd <= 0) {
                continue;
            }
            List<Encomenda> grupo = alocaveis.subList(inicio, inicio + qtd);
            inicio += qtd;

            RotaEntregador rota = otimizadorRota.otimizar(
                    empresa, disponiveis.get(i), grupo, clientesPorId, precoCombustivelPorLitro);
            rotas.add(rota);
        }

        return new ResultadoRoteirizacao(rotas, excedentes, alvosDaLoja.size());
    }

    private double calcularAngulo(PontoMapa base, Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente não encontrado para cálculo angular.");
        }
        PontoMapa dest = cliente.getPontoEndereco();
        return Math.atan2(dest.getLat() - base.getLat(), dest.getLon() - base.getLon());
    }

    // Distribui uma entrega por vez em rodadas para equilibrar a carga entre os entregadores
    private int[] dividirCotasBalanceadas(int totalAlocar, List<Entregador> disponiveis) {
        int m = disponiveis.size();
        int[] cotas = new int[m];
        int faltam = totalAlocar;

        while (faltam > 0) {
            boolean distribuiu = false;
            for (int i = 0; i < m && faltam > 0; i++) {
                if (cotas[i] < disponiveis.get(i).getCapacidadeMaxima()) {
                    cotas[i]++;
                    faltam--;
                    distribuiu = true;
                }
            }
            if (!distribuiu) {
                break;
            }
        }
        return cotas;
    }
}
