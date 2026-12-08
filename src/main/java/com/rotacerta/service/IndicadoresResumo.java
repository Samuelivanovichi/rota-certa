package com.rotacerta.service;

import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.StatusPedido;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class IndicadoresResumo {
    public int totalCadastrados, concluidas, naoRealizadas, emAndamento, reagendados;
    public double percentualSucesso;
    public ArrayList<MotivoContagem> motivos = new ArrayList<>();
    public ArrayList<DesempenhoEntregador> entregadores = new ArrayList<>();

    public static IndicadoresResumo calcular(List<Pedido> pedidosEmpresa, String periodo, List<Entregador> listaEntregadores) {
        IndicadoresResumo resumo = new IndicadoresResumo();
        ArrayList<Pedido> filtrados = filtrarPeriodo(pedidosEmpresa, periodo);
        resumo.totalCadastrados = filtrados.size();

        for (Pedido pedido : filtrados) {
            if (pedido.getStatus() == StatusPedido.ENTREGUE) resumo.concluidas++;
            else if (pedido.getStatus() == StatusPedido.NAO_REALIZADO) resumo.naoRealizadas++;
            else resumo.emAndamento++;

            if (pedido.isFoiReagendado() || pedido.getStatus() == StatusPedido.REAGENDADO
                    || pedido.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
                resumo.reagendados++;
            }
            for (String motivo : pedido.getMotivosInsucesso()) {
                somarMotivo(resumo.motivos, motivo);
            }
        }

        resumo.motivos.sort(Comparator.comparingInt((MotivoContagem m) -> m.quantidade).reversed());

        int finalizadas = resumo.concluidas + resumo.naoRealizadas;
        resumo.percentualSucesso = finalizadas == 0 ? 0.0 : (resumo.concluidas * 100.0) / finalizadas;

        for (Entregador entregador : listaEntregadores) {
            int total = 0, entregasOk = 0, falhas = 0, emAberto = 0;
            for (Pedido pedido : filtrados) {
                if (entregador.getId().equals(pedido.getEntregadorId())) {
                    total++;
                    if (pedido.getStatus() == StatusPedido.ENTREGUE) entregasOk++;
                    else if (pedido.getStatus() == StatusPedido.NAO_REALIZADO) falhas++;
                    else emAberto++;
                }
            }
            double taxa = (entregasOk + falhas) == 0 ? 0.0 : (entregasOk * 100.0) / (entregasOk + falhas);
            resumo.entregadores.add(new DesempenhoEntregador(entregador.getNome(), total, entregasOk, falhas, emAberto, taxa));
        }
        return resumo;
    }

    private static ArrayList<Pedido> filtrarPeriodo(List<Pedido> lista, String periodo) {
        ArrayList<Pedido> resultado = new ArrayList<>();
        if (periodo == null || periodo.equals("Todos os períodos")) {
            resultado.addAll(lista);
            return resultado;
        }
        LocalDate hoje = LocalDate.now();
        LocalDate limite;
        switch (periodo) {
            case "Hoje":
                limite = hoje;
                break;
            case "Últimos 7 dias":
                limite = hoje.minusDays(7);
                break;
            case "Últimos 30 dias":
                limite = hoje.minusDays(30);
                break;
            default:
                throw new IllegalArgumentException("Período inválido: " + periodo);
        }

        for (Pedido pedido : lista) {
            if (periodo.equals("Hoje")) {
                if (pedido.getDataPrevista().equals(hoje) || pedido.getDataCadastro().equals(hoje)) {
                    resultado.add(pedido);
                }
            } else if (!pedido.getDataPrevista().isBefore(limite) || !pedido.getDataCadastro().isBefore(limite)) {
                resultado.add(pedido);
            }
        }
        return resultado;
    }

    private static String normalizarTexto(String texto) {
        String semAcentos = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcentos.toLowerCase(Locale.ROOT);
    }

    private static void somarMotivo(ArrayList<MotivoContagem> lista, String motivo) {
        String chaveNova = normalizarTexto(motivo);
        for (MotivoContagem item : lista) {
            if (normalizarTexto(item.motivo).equals(chaveNova)) {
                item.quantidade++;
                return;
            }
        }
        lista.add(new MotivoContagem(motivo.trim(), 1));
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