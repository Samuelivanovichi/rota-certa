package com.rotacerta.model;

import java.util.ArrayList;
import java.util.List;

// Guarda a rota pronta de um entregador (ordem dos pedidos, caminho e valores)
public class RotaEntregador {
    private Entregador entregador;
    private Empresa empresa;
    private ArrayList<Encomenda> encomendasOrdenadas;
    private ArrayList<PontoMapa> caminhoCompletoNos;
    private double distanciaTotalKm, tempoEstimadoMin, custoCombustivel, distanciaSemOtimizacaoKm;

    public RotaEntregador(Entregador entregador, Empresa empresa,
                          List<Encomenda> encomendasOrdenadas, List<PontoMapa> caminhoCompletoNos,
                          double distanciaTotalKm, double tempoEstimadoMin,
                          double custoCombustivel, double distanciaSemOtimizacaoKm) {
        if (entregador == null || empresa == null) {
            throw new IllegalArgumentException("Entregador e empresa sao obrigatorios na rota.");
        }
        this.entregador = entregador;
        this.empresa = empresa;
        this.encomendasOrdenadas = new ArrayList<>(encomendasOrdenadas);
        this.caminhoCompletoNos = new ArrayList<>(caminhoCompletoNos);
        this.distanciaTotalKm = distanciaTotalKm;
        this.tempoEstimadoMin = tempoEstimadoMin;
        this.custoCombustivel = custoCombustivel;
        this.distanciaSemOtimizacaoKm = distanciaSemOtimizacaoKm;
    }

    public Entregador getEntregador() {
        return entregador;
    }

    public Empresa getEmpresa() {
        return empresa;
    }

    public ArrayList<Encomenda> getEncomendasOrdenadas() {
        return encomendasOrdenadas;
    }

    public ArrayList<PontoMapa> getCaminhoCompletoNos() {
        return caminhoCompletoNos;
    }

    public double getDistanciaTotalKm() {
        return distanciaTotalKm;
    }

    public double getTempoEstimadoMin() {
        return tempoEstimadoMin;
    }

    public double getCustoCombustivel() {
        return custoCombustivel;
    }

    public double getDistanciaSemOtimizacaoKm() {
        return distanciaSemOtimizacaoKm;
    }

    public double getEconomiaKm() {
        return Math.max(0.0, distanciaSemOtimizacaoKm - distanciaTotalKm);
    }

    public double getEconomiaPercentual() {
        if (distanciaSemOtimizacaoKm <= 0.0001) {
            return 0.0;
        }
        return (getEconomiaKm() / distanciaSemOtimizacaoKm) * 100.0;
    }
}
