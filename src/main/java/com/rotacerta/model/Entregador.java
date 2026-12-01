package com.rotacerta.model;

import java.security.SecureRandom;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Representa um entregador cadastrado no Rota Certa.
 * Pode trabalhar vinculado a uma ou mais empresas (adicionado pelo código {@code ENT-XXXX})
 * e também receber entregas publicadas no mural do Rota Certa por lojas onde não possui vínculo.
 * Cada veículo possui seu próprio consumo informado em km/L e usa a velocidade fixa do {@link TipoVeiculo}.
 */
public class Entregador extends Usuario {
    private static final SecureRandom RANDOM = new SecureRandom();

    private TipoVeiculo veiculo;
    private double consumoKmPorLitro;
    private int capacidadeMaxima;
    private boolean disponivel;
    private String corRotaHex;
    private String codigoVinculo;
    private final Set<String> empresasVinculadasIds = new LinkedHashSet<>();

    public Entregador(
            String id,
            String nome,
            String login,
            String senha,
            TipoVeiculo veiculo,
            int capacidadeMaxima,
            boolean disponivel,
            String corRotaHex) {
        this(id, nome, login, senha, veiculo, veiculo.getRendimentoKmPorLitro(),
                capacidadeMaxima, disponivel, corRotaHex, gerarCodigoVinculoPadrao(), Set.of());
    }

    public Entregador(
            String id,
            String nome,
            String login,
            String senha,
            TipoVeiculo veiculo,
            double consumoKmPorLitro,
            int capacidadeMaxima,
            boolean disponivel,
            String corRotaHex,
            String codigoVinculo,
            Collection<String> empresasVinculadasIds) {
        super(id, nome, login, senha, PerfilUsuario.ENTREGADOR);
        if (capacidadeMaxima <= 0) {
            throw new IllegalArgumentException("Capacidade máxima do entregador deve ser positiva");
        }
        this.veiculo = Objects.requireNonNull(veiculo, "Tipo de veículo é obrigatório");
        setConsumoKmPorLitro(consumoKmPorLitro);
        this.capacidadeMaxima = capacidadeMaxima;
        this.disponivel = disponivel;
        this.corRotaHex = (corRotaHex == null || corRotaHex.isBlank()) ? "#2563EB" : corRotaHex.trim();
        this.codigoVinculo = (codigoVinculo == null || codigoVinculo.isBlank())
                ? gerarCodigoVinculoPadrao()
                : codigoVinculo.trim().toUpperCase();
        if (empresasVinculadasIds != null) {
            for (String empId : empresasVinculadasIds) {
                if (empId != null && !empId.isBlank()) {
                    this.empresasVinculadasIds.add(empId.trim());
                }
            }
        }
    }

    public static String gerarCodigoVinculoPadrao() {
        return "ENT-" + (1000 + RANDOM.nextInt(9000));
    }

    public TipoVeiculo getVeiculo() {
        return veiculo;
    }

    public void setVeiculo(TipoVeiculo veiculo) {
        this.veiculo = Objects.requireNonNull(veiculo, "Tipo de veículo não pode ser nulo");
        if (veiculo == TipoVeiculo.BICICLETA) {
            this.consumoKmPorLitro = 0.0;
        }
    }

    public double getConsumoKmPorLitro() {
        return consumoKmPorLitro;
    }

    public void setConsumoKmPorLitro(double consumoKmPorLitro) {
        if (this.veiculo == TipoVeiculo.BICICLETA) {
            this.consumoKmPorLitro = 0.0;
            return;
        }
        if (consumoKmPorLitro <= 0.0) {
            throw new IllegalArgumentException("Consumo do veículo (km/L) deve ser maior que zero.");
        }
        this.consumoKmPorLitro = consumoKmPorLitro;
    }

    public double calcularCustoCombustivel(double distanciaKm, double precoLitro) {
        return veiculo.calcularCustoCombustivel(distanciaKm, precoLitro, consumoKmPorLitro);
    }

    public int getCapacidadeMaxima() {
        return capacidadeMaxima;
    }

    public void setCapacidadeMaxima(int capacidadeMaxima) {
        if (capacidadeMaxima <= 0) {
            throw new IllegalArgumentException("Capacidade máxima deve ser maior que zero");
        }
        this.capacidadeMaxima = capacidadeMaxima;
    }

    public boolean isDisponivel() {
        return disponivel;
    }

    public void setDisponivel(boolean disponivel) {
        this.disponivel = disponivel;
    }

    public String getCorRotaHex() {
        return corRotaHex;
    }

    public void setCorRotaHex(String corRotaHex) {
        if (corRotaHex != null && !corRotaHex.isBlank()) {
            this.corRotaHex = corRotaHex.trim();
        }
    }

    public String getCodigoVinculo() {
        return codigoVinculo;
    }

    public void setCodigoVinculo(String codigoVinculo) {
        if (codigoVinculo != null && !codigoVinculo.isBlank()) {
            this.codigoVinculo = codigoVinculo.trim().toUpperCase();
        }
    }

    public Set<String> getEmpresasVinculadasIds() {
        return Collections.unmodifiableSet(empresasVinculadasIds);
    }

    public boolean isVinculadoAEmpresa(String empresaId) {
        return empresaId != null && empresasVinculadasIds.contains(empresaId);
    }

    public void vincularEmpresa(String empresaId) {
        if (empresaId != null && !empresaId.isBlank()) {
            empresasVinculadasIds.add(empresaId.trim());
        }
    }

    public void desvincularEmpresa(String empresaId) {
        if (empresaId != null) {
            empresasVinculadasIds.remove(empresaId);
        }
    }

    @Override
    public String getResumoContextual() {
        String consumoTxt = veiculo == TipoVeiculo.BICICLETA
                ? "0 km/L"
                : String.format("%.1f km/L", consumoKmPorLitro);
        return veiculo.getDescricao() + " (" + consumoTxt + ") • " + codigoVinculo;
    }
}
