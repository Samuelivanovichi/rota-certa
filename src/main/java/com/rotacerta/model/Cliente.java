package com.rotacerta.model;

import java.util.Collection;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * Representa um cliente com endereço no mapa de Vitória da Conquista.
 * Possui um código de vínculo (CL-XXXX) e guarda os IDs das empresas onde está cadastrado.
 */
public class Cliente extends Usuario {
    private static final Random RANDOM = new Random();

    private String telefone;
    private PontoMapa pontoEndereco;
    private String codigoVinculo;
    private final Set<String> empresasVinculadasIds = new HashSet<>();

    public Cliente(String id, String nome, String login, String senha, String telefone, PontoMapa pontoEndereco) {
        this(id, nome, login, senha, telefone, pontoEndereco, gerarCodigoVinculoPadrao(), new HashSet<>());
    }

    public Cliente(
            String id,
            String nome,
            String login,
            String senha,
            String telefone,
            PontoMapa pontoEndereco,
            String codigoVinculo,
            Collection<String> empresasVinculadasIds) {
        super(id, nome, login, senha, PerfilUsuario.CLIENTE);
        if (pontoEndereco == null) {
            throw new IllegalArgumentException("Endereço do cliente é obrigatório.");
        }
        this.telefone = telefone == null ? "" : telefone.trim();
        this.pontoEndereco = pontoEndereco;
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
        return "CL-" + (1000 + RANDOM.nextInt(9000));
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone == null ? "" : telefone.trim();
    }

    public PontoMapa getPontoEndereco() {
        return pontoEndereco;
    }

    public void setPontoEndereco(PontoMapa pontoEndereco) {
        if (pontoEndereco == null) {
            throw new IllegalArgumentException("Endereço do cliente não pode ser nulo.");
        }
        this.pontoEndereco = pontoEndereco;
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
        return new HashSet<>(empresasVinculadasIds);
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
        return pontoEndereco.getBairro() + " • Cód. " + codigoVinculo;
    }
}
