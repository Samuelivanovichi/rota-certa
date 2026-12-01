package com.rotacerta.model;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Resultado completo da otimização de rota (TSP + A*) para um entregador específico,
 * partindo e retornando ao pontoBase da empresa remetente.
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
        this.entregador = Objects.requireNonNull(entregador, "Entregador é obrigatório");
        this.empresa = Objects.requireNonNull(empresa, "Empresa é obrigatória");
        this.encomendasOrdenadas = Collections.unmodifiableList(List.copyOf(encomendasOrdenadas));
        this.caminhoCompletoNos = Collections.unmodifiableList(List.copyOf(caminhoCompletoNos));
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

    /**
     * Quilometragem economizada comparando a rota otimizada (NN + 2-Opt) com a ordem bruta de cadastro.
     */
    public double getEconomiaKm() {
        return Math.max(0.0, distanciaSemOtimizacaoKm - distanciaTotalKm);
    }

    /**
     * Percentual de economia de distância obtido pela otimização TSP.
     */
    public double getEconomiaPercentual() {
        if (distanciaSemOtimizacaoKm <= 1e-6) {
            return 0.0;
        }
        return (getEconomiaKm() / distanciaSemOtimizacaoKm) * 100.0;
    }
}
