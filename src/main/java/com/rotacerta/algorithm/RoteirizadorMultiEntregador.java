package com.rotacerta.algorithm;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Distribui as entregas entre vários entregadores disponíveis (CVRP).
 * Ordena os clientes pelo ângulo em volta da loja (Sweep Algorithm) para agrupar
 * paradas próximas e chama o OtimizadorRota (Vizinho Mais Próximo + 2-Opt) em cada grupo.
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
            this.rotas = new ArrayList<>(rotas);
            this.encomendasExcedentes = new ArrayList<>(encomendasExcedentes);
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

        List<Encomenda> confirmadas = new ArrayList<>();
        for (Encomenda e : encomendasDaEmpresa) {
            if (e.getEmpresaId().equals(empresa.getId()) && e.getStatus() == StatusEntrega.CONFIRMADA) {
                confirmadas.add(e);
            }
        }
        return calcularRotasParaLista(empresa, confirmadas, entregadoresCadastrados, clientesPorId, precoCombustivelPorLitro, false);
    }

    public ResultadoRoteirizacao calcularRotasParaLista(
            Empresa empresa,
            List<Encomenda> encomendasAlvo,
            List<Entregador> entregadoresSelecionados,
            Map<String, Cliente> clientesPorId,
            double precoCombustivelPorLitro) {
        return calcularRotasParaLista(empresa, encomendasAlvo, entregadoresSelecionados, clientesPorId, precoCombustivelPorLitro, false);
    }

    /**
     * Calcula ou recalcula rotas otimizadas sobre uma lista específica de entregas da loja.
     * Quando cobrirTodasMesmoAcimaDaCapacidade for true e houver pelo menos 1 entregador
     * selecionado, todas as entregas são distribuídas entre os entregadores ativos.
     */
    public ResultadoRoteirizacao calcularRotasParaLista(
            Empresa empresa,
            List<Encomenda> encomendasAlvo,
            List<Entregador> entregadoresSelecionados,
            Map<String, Cliente> clientesPorId,
            double precoCombustivelPorLitro,
            boolean cobrirTodasMesmoAcimaDaCapacidade) {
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
            return new ResultadoRoteirizacao(new ArrayList<>(), new ArrayList<>(), 0);
        }

        List<Entregador> disponiveis = new ArrayList<>();
        for (Entregador ent : entregadoresSelecionados) {
            if (ent.isDisponivel() && ent.getCapacidadeMaxima() > 0) {
                disponiveis.add(ent);
            }
        }
        disponiveis.sort(new Comparator<Entregador>() {
            @Override
            public int compare(Entregador e1, Entregador e2) {
                return e1.getId().compareTo(e2.getId());
            }
        });

        if (disponiveis.isEmpty()) {
            return new ResultadoRoteirizacao(new ArrayList<>(), alvosDaLoja, alvosDaLoja.size());
        }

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

        int totalAlocar;
        List<Encomenda> alocaveis;
        List<Encomenda> excedentes;
        int[] cotas;

        if (cobrirTodasMesmoAcimaDaCapacidade) {
            totalAlocar = ordenadasPorAngulo.size();
            alocaveis = new ArrayList<>(ordenadasPorAngulo);
            excedentes = new ArrayList<>();
            cotas = dividirCotasCobrindoTodas(totalAlocar, disponiveis);
        } else {
            totalAlocar = Math.min(ordenadasPorAngulo.size(), capacidadeTotal);
            alocaveis = new ArrayList<>(ordenadasPorAngulo.subList(0, totalAlocar));
            if (totalAlocar < ordenadasPorAngulo.size()) {
                excedentes = new ArrayList<>(ordenadasPorAngulo.subList(totalAlocar, ordenadasPorAngulo.size()));
            } else {
                excedentes = new ArrayList<>();
            }
            cotas = dividirCotasBalanceadas(totalAlocar, disponiveis);
        }

        List<RotaEntregador> rotas = new ArrayList<>();
        int inicio = 0;
        for (int i = 0; i < disponiveis.size(); i++) {
            int qtd = cotas[i];
            if (qtd <= 0) {
                continue;
            }
            List<Encomenda> grupo = new ArrayList<>(alocaveis.subList(inicio, inicio + qtd));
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

    // Divide primeiro respeitando as capacidades; se sobrar entrega, distribui entre os ativos
    private int[] dividirCotasCobrindoTodas(int totalAlocar, List<Entregador> disponiveis) {
        int[] cotas = dividirCotasBalanceadas(totalAlocar, disponiveis);
        int alocadas = 0;
        for (int c : cotas) {
            alocadas += c;
        }
        int faltam = totalAlocar - alocadas;
        int idx = 0;
        while (faltam > 0) {
            cotas[idx % disponiveis.size()]++;
            faltam--;
            idx++;
        }
        return cotas;
    }
}
