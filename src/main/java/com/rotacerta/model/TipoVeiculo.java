package com.rotacerta.model;

// Tipos de veiculo com velocidade media fixa por tipo e consumo sugerido
public enum TipoVeiculo {
    MOTO("Moto", 35.0, 35.0),
    CARRO("Carro", 10.0, 28.0),
    BICICLETA("Bicicleta", 0.0, 15.0);

    private String descricao;
    private double rendimentoPadraoKmPorLitro;
    private double velocidadeMediaKmH;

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

    // Calcula o gasto de combustivel com a media km/L daquele veiculo
    public double calcularCustoCombustivel(double distanciaKm, double precoLitro, double consumoVeiculoKmPorLitro) {
        if (this == BICICLETA || consumoVeiculoKmPorLitro <= 0.0 || distanciaKm <= 0.0 || precoLitro <= 0.0) {
            return 0.0;
        }
        return (distanciaKm / consumoVeiculoKmPorLitro) * precoLitro;
    }

    public double calcularCustoCombustivel(double distanciaKm, double precoLitro) {
        return calcularCustoCombustivel(distanciaKm, precoLitro, rendimentoPadraoKmPorLitro);
    }

    // Tempo estimado em minutos usando a velocidade fixa do tipo do veiculo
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
