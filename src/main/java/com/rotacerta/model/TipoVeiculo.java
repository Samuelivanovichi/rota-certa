package com.rotacerta.model;

/**
 * Tipos de veículos suportados no Rota Certa.
 * A velocidade média urbana (km/h) é fixa pelo tipo do veículo, enquanto o consumo
 * padrão (km/L) serve apenas como sugestão inicial — cada veículo cadastrado pode
 * informar sua própria média real de km/L.
 */
public enum TipoVeiculo {
    MOTO("Moto", 35.0, 35.0),
    CARRO("Carro", 10.0, 28.0),
    BICICLETA("Bicicleta", 0.0, 15.0);

    private final String descricao;
    private final double rendimentoPadraoKmPorLitro;
    private final double velocidadeMediaKmH;

    TipoVeiculo(String descricao, double rendimentoPadraoKmPorLitro, double velocidadeMediaKmH) {
        this.descricao = descricao;
        this.rendimentoPadraoKmPorLitro = rendimentoPadraoKmPorLitro;
        this.velocidadeMediaKmH = velocidadeMediaKmH;
    }

    public String getDescricao() {
        return descricao;
    }

    public double getRendimentoKmPorLitro() {
        return rendimentoPadraoKmPorLitro;
    }

    public double getVelocidadeMediaKmH() {
        return velocidadeMediaKmH;
    }

    /**
     * Calcula o custo de combustível usando o consumo específico informado para o veículo.
     */
    public double calcularCustoCombustivel(double distanciaKm, double precoLitro, double consumoVeiculoKmPorLitro) {
        if (this == BICICLETA || consumoVeiculoKmPorLitro <= 0.0 || distanciaKm <= 0.0 || precoLitro <= 0.0) {
            return 0.0;
        }
        return (distanciaKm / consumoVeiculoKmPorLitro) * precoLitro;
    }

    /**
     * Sobrecarga usando o rendimento padrão do tipo do veículo.
     */
    public double calcularCustoCombustivel(double distanciaKm, double precoLitro) {
        return calcularCustoCombustivel(distanciaKm, precoLitro, rendimentoPadraoKmPorLitro);
    }

    /**
     * Calcula o tempo estimado em minutos usando a velocidade média fixa do tipo do veículo.
     */
    public double calcularTempoEstimadoMin(double distanciaKm) {
        if (velocidadeMediaKmH <= 0.0 || distanciaKm <= 0.0) {
            return 0.0;
        }
        return (distanciaKm / velocidadeMediaKmH) * 60.0;
    }

    @Override
    public String toString() {
        return String.format("%s (média %.0f km/h)", descricao, velocidadeMediaKmH);
    }
}
