package com.rotacerta.algorithm;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;

import java.util.ArrayList;
import java.util.List;

// Divide as entregas entre os entregadores ativos da loja e otimiza cada rota
public class RoteirizadorMultiEntregador {

    private OtimizadorRota otimizadorRota;

    public RoteirizadorMultiEntregador(GrafoConquista grafo) {
        this.otimizadorRota = new OtimizadorRota(grafo);
    }

    public static class ResultadoRoteirizacao {
        private ArrayList<RotaEntregador> rotas;
        private ArrayList<Encomenda> encomendasExcedentes;
        private int totalConfirmadasConsideradas;

        public ResultadoRoteirizacao(List<RotaEntregador> rotas, List<Encomenda> encomendasExcedentes,
                                     int totalConfirmadasConsideradas) {
            this.rotas = new ArrayList<>(rotas);
            this.encomendasExcedentes = new ArrayList<>(encomendasExcedentes);
            this.totalConfirmadasConsideradas = totalConfirmadasConsideradas;
        }

        public ArrayList<RotaEntregador> getRotas() {
            return rotas;
        }

        public ArrayList<Encomenda> getEncomendasExcedentes() {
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
            if (bruto <= 0.0001) {
                return 0.0;
            }
            return (getEconomiaTotalKm() / bruto) * 100.0;
        }
    }

    public ResultadoRoteirizacao calcularRotas(Empresa empresa, List<Encomenda> encomendasDaEmpresa,
                                               List<Entregador> entregadoresCadastrados, List<Cliente> clientes,
                                               double precoCombustivelPorLitro) {
        if (empresa == null || encomendasDaEmpresa == null || entregadoresCadastrados == null || clientes == null) {
            throw new IllegalArgumentException("Dados obrigatorios nulos no roteirizador.");
        }

        ArrayList<Encomenda> confirmadas = new ArrayList<>();
        for (Encomenda e : encomendasDaEmpresa) {
            if (e.getEmpresaId().equals(empresa.getId()) && e.getStatus() == StatusEntrega.CONFIRMADA) {
                confirmadas.add(e);
            }
        }
        return calcularRotasParaLista(empresa, confirmadas, entregadoresCadastrados, clientes, precoCombustivelPorLitro, false);
    }

    public ResultadoRoteirizacao calcularRotasParaLista(Empresa empresa, List<Encomenda> encomendasAlvo,
                                                        List<Entregador> entregadoresSelecionados, List<Cliente> clientes,
                                                        double precoCombustivelPorLitro) {
        return calcularRotasParaLista(empresa, encomendasAlvo, entregadoresSelecionados, clientes, precoCombustivelPorLitro, false);
    }

    // Recalcula as rotas para a lista informada. Se cobrirTodas for true, divide tudo entre os ativos
    public ResultadoRoteirizacao calcularRotasParaLista(Empresa empresa, List<Encomenda> encomendasAlvo,
                                                        List<Entregador> entregadoresSelecionados, List<Cliente> clientes,
                                                        double precoCombustivelPorLitro, boolean cobrirTodas) {
        if (empresa == null || encomendasAlvo == null || entregadoresSelecionados == null || clientes == null) {
            throw new IllegalArgumentException("Dados obrigatorios nulos no roteirizador.");
        }

        ArrayList<Encomenda> alvosDaLoja = new ArrayList<>();
        for (Encomenda e : encomendasAlvo) {
            if (e.getEmpresaId().equals(empresa.getId())) {
                alvosDaLoja.add(e);
            }
        }
        if (alvosDaLoja.isEmpty()) {
            return new ResultadoRoteirizacao(new ArrayList<>(), new ArrayList<>(), 0);
        }

        ArrayList<Entregador> disponiveis = new ArrayList<>();
        for (Entregador ent : entregadoresSelecionados) {
            if (ent.isDisponivel() && ent.getCapacidadeMaxima() > 0) {
                disponiveis.add(ent);
            }
        }
        ordenarEntregadoresPorId(disponiveis);

        if (disponiveis.isEmpty()) {
            return new ResultadoRoteirizacao(new ArrayList<>(), alvosDaLoja, alvosDaLoja.size());
        }

        // Ordena os pedidos por regiao (angulo em volta da loja) para agrupar entregas proximas
        ArrayList<Encomenda> ordenadas = new ArrayList<>(alvosDaLoja);
        ordenarEncomendasPorRegiao(ordenadas, empresa.getPontoBase(), clientes);

        int capacidadeTotal = 0;
        for (Entregador ent : disponiveis) {
            capacidadeTotal += ent.getCapacidadeMaxima();
        }

        ArrayList<Encomenda> alocaveis = new ArrayList<>();
        ArrayList<Encomenda> excedentes = new ArrayList<>();
        int[] cotas;

        if (cobrirTodas) {
            alocaveis.addAll(ordenadas);
            cotas = dividirCotasCobrindoTodas(alocaveis.size(), disponiveis);
        } else {
            int totalAlocar = Math.min(ordenadas.size(), capacidadeTotal);
            for (int i = 0; i < ordenadas.size(); i++) {
                if (i < totalAlocar) {
                    alocaveis.add(ordenadas.get(i));
                } else {
                    excedentes.add(ordenadas.get(i));
                }
            }
            cotas = dividirCotasBalanceadas(totalAlocar, disponiveis);
        }

        ArrayList<RotaEntregador> rotas = new ArrayList<>();
        int inicio = 0;
        for (int i = 0; i < disponiveis.size(); i++) {
            int qtd = cotas[i];
            if (qtd <= 0) {
                continue;
            }
            ArrayList<Encomenda> grupo = new ArrayList<>();
            for (int j = 0; j < qtd; j++) {
                grupo.add(alocaveis.get(inicio + j));
            }
            inicio += qtd;

            RotaEntregador rota = otimizadorRota.otimizar(
                    empresa, disponiveis.get(i), grupo, clientes, precoCombustivelPorLitro);
            rotas.add(rota);
        }

        return new ResultadoRoteirizacao(rotas, excedentes, alvosDaLoja.size());
    }

    private void ordenarEntregadoresPorId(ArrayList<Entregador> lista) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).getId().compareTo(lista.get(j).getId()) > 0) {
                    Entregador aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }
    }

    private void ordenarEncomendasPorRegiao(ArrayList<Encomenda> lista, PontoMapa base, List<Cliente> clientes) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                double a1 = calcularAngulo(base, buscarCliente(clientes, lista.get(i).getClienteId()));
                double a2 = calcularAngulo(base, buscarCliente(clientes, lista.get(j).getClienteId()));
                if (a1 > a2) {
                    Encomenda aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }
    }

    private Cliente buscarCliente(List<Cliente> clientes, String clienteId) {
        for (Cliente c : clientes) {
            if (c.getId().equals(clienteId)) {
                return c;
            }
        }
        throw new IllegalArgumentException("Cliente nao encontrado: " + clienteId);
    }

    private double calcularAngulo(PontoMapa base, Cliente cliente) {
        PontoMapa dest = cliente.getPontoEndereco();
        return Math.atan2(dest.getLat() - base.getLat(), dest.getLon() - base.getLon());
    }

    private int[] dividirCotasBalanceadas(int totalAlocar, ArrayList<Entregador> disponiveis) {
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

    private int[] dividirCotasCobrindoTodas(int totalAlocar, ArrayList<Entregador> disponiveis) {
        int[] cotas = dividirCotasBalanceadas(totalAlocar, disponiveis);
        int alocados = 0;
        for (int q : cotas) {
            alocados += q;
        }
        int faltam = totalAlocar - alocados;
        int idx = 0;
        while (faltam > 0) {
            cotas[idx % cotas.length]++;
            faltam--;
            idx++;
        }
        return cotas;
    }
}
