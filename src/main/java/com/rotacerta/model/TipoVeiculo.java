package com.rotacerta.model;

// Tipos de veiculo usados pelos entregadores
public enum TipoVeiculo {
    MOTO("Moto", 35.0),
    CARRO("Carro", 10.0),
    BICICLETA("Bicicleta", 0.0);

    private String descricao;
    private double consumoPadraoKmPorLitro;

    TipoVeiculo(String descricao, double consumoPadraoKmPorLitro) {
        this.descricao = descricao;
        this.consumoPadraoKmPorLitro = consumoPadraoKmPorLitro;
    }

    public String getDescricao() {
        return descricao;
    }

    public double getConsumoPadraoKmPorLitro() {
        return consumoPadraoKmPorLitro;
    }

    public double calcularCustoCombustivel(double distanciaKm, double precoLitro, double consumoVeiculo) {
        if (this == BICICLETA || consumoVeiculo <= 0.0 || distanciaKm <= 0.0 || precoLitro <= 0.0) {
            return 0.0;
        }
        return (distanciaKm / consumoVeiculo) * precoLitro;
    }

    @Override
    public String toString() {
        if (this == BICICLETA) {
            return descricao + " (sem combustível)";
        }
        return String.format("%s (média %.0f km/L)", descricao, consumoPadraoKmPorLitro);
    }
}
