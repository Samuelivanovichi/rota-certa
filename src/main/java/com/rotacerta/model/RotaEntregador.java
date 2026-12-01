package com.rotacerta.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Guarda o resultado da rota calculada para um entregador.
 */
public class RotaEntregador {
    private final Entregador entregador;
    private final Empresa empresa;
    private final List<Encomenda> encomendasOrdenadas;
    private final List<PontoMapa> caminhoCompletoNos;
    private final double distanciaTotalKm;
    private final double tempoEstimadoMin;
    private final double custoCombustivel;
    private final double distanciaSemOtimizacaoKm;

    public RotaEntregador(
            Entregador entregador,
            Empresa empresa,
            List<Encomenda> encomendasOrdenadas,
            List<PontoMapa> caminhoCompletoNos,
            double distanciaTotalKm,
            double tempoEstimadoMin,
            double custoCombustivel,
            double distanciaSemOtimizacaoKm) {
        if (entregador == null) {
            throw new IllegalArgumentException("Entregador é obrigatório.");
        }
        if (empresa == null) {
            throw new IllegalArgumentException("Empresa é obrigatória.");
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

    public List<Encomenda> getEncomendasOrdenadas() {
        return encomendasOrdenadas;
    }

    public List<PontoMapa> getCaminhoCompletoNos() {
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
        if (distanciaSemOtimizacaoKm <= 1e-6) {
            return 0.0;
        }
        return (getEconomiaKm() / distanciaSemOtimizacaoKm) * 100.0;
    }
}
