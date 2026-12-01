package com.rotacerta.controller;

import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.StatusPedido;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Calcula os indicadores do dashboard da empresa usando apenas ArrayList
public class IndicadoresResumo {
    public int totalCadastrados, concluidas, naoRealizadas, emAndamento, reagendados;
    public double percentualSucesso;
    public ArrayList<MotivoContagem> motivos = new ArrayList<>();
    public ArrayList<DesempenhoEntregador> entregadores = new ArrayList<>();

    public static IndicadoresResumo calcular(List<Pedido> pedidosEmpresa, String periodo, List<Entregador> listaEnt) {
        IndicadoresResumo r = new IndicadoresResumo();
        ArrayList<Pedido> filtrados = filtrarPeriodo(pedidosEmpresa, periodo);
        r.totalCadastrados = filtrados.size();

        for (Pedido p : filtrados) {
            if (p.getStatus() == StatusPedido.ENTREGUE) r.concluidas++;
            else if (p.getStatus() == StatusPedido.NAO_REALIZADO) r.naoRealizadas++;
            else r.emAndamento++;

            if (p.isFoiReagendado() || p.getStatus() == StatusPedido.REAGENDADO
                    || p.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
                r.reagendados++;
            }
            for (String m : p.getMotivosInsucesso()) {
                somarMotivo(r.motivos, m);
            }
        }

        // ordena motivos do mais frequente para o menos frequente
        for (int i = 0; i < r.motivos.size() - 1; i++) {
            for (int j = i + 1; j < r.motivos.size(); j++) {
                if (r.motivos.get(j).quantidade > r.motivos.get(i).quantidade) {
                    MotivoContagem aux = r.motivos.get(i);
                    r.motivos.set(i, r.motivos.get(j));
                    r.motivos.set(j, aux);
                }
            }
        }

        int finalizadas = r.concluidas + r.naoRealizadas;
        r.percentualSucesso = finalizadas == 0 ? 0.0 : (r.concluidas * 100.0) / finalizadas;

        for (Entregador e : listaEnt) {
            int tot = 0, ok = 0, falha = 0, aberto = 0;
            for (Pedido p : filtrados) {
                if (e.getId().equals(p.getEntregadorId())) {
                    tot++;
                    if (p.getStatus() == StatusPedido.ENTREGUE) ok++;
                    else if (p.getStatus() == StatusPedido.NAO_REALIZADO) falha++;
                    else aberto++;
                }
            }
            double taxa = (ok + falha) == 0 ? 0.0 : (ok * 100.0) / (ok + falha);
            r.entregadores.add(new DesempenhoEntregador(e.getNome(), tot, ok, falha, aberto, taxa));
        }
        return r;
    }

    private static ArrayList<Pedido> filtrarPeriodo(List<Pedido> lista, String periodo) {
        ArrayList<Pedido> res = new ArrayList<>();
        if (periodo == null || periodo.equals("Todos os períodos")) {
            res.addAll(lista);
            return res;
        }
        LocalDate hoje = LocalDate.now();
        LocalDate limite = periodo.equals("Últimos 7 dias") ? hoje.minusDays(7)
                : (periodo.equals("Últimos 30 dias") ? hoje.minusDays(30) : hoje);
        for (Pedido p : lista) {
            if (periodo.equals("Hoje")) {
                if (p.getDataPrevista().equals(hoje) || p.getDataCadastro().equals(hoje)) res.add(p);
            } else if (!p.getDataPrevista().isBefore(limite) || !p.getDataCadastro().isBefore(limite)) {
                res.add(p);
            }
        }
        return res;
    }

    private static void somarMotivo(ArrayList<MotivoContagem> lista, String motivo) {
        for (MotivoContagem item : lista) {
            if (item.motivo.equalsIgnoreCase(motivo)) {
                item.quantidade++;
                return;
            }
        }
        lista.add(new MotivoContagem(motivo, 1));
    }

    public static class MotivoContagem {
        public String motivo;
        public int quantidade;

        public MotivoContagem(String motivo, int quantidade) {
            this.motivo = motivo;
            this.quantidade = quantidade;
        }
    }

    public static class DesempenhoEntregador {
        public String nome;
        public int total, concluidas, naoRealizadas, pendentes;
        public double taxa;

        public DesempenhoEntregador(String nome, int total, int concluidas, int naoRealizadas, int pendentes, double taxa) {
            this.nome = nome;
            this.total = total;
            this.concluidas = concluidas;
            this.naoRealizadas = naoRealizadas;
            this.pendentes = pendentes;
            this.taxa = taxa;
        }
    }
}
