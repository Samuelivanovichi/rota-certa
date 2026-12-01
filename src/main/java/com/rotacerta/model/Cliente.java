package com.rotacerta.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Cliente com endereco na cidade e codigo para vincular nas lojas
public class Cliente extends Usuario {
    private static final Random RANDOM = new Random();

    private String telefone, codigoVinculo;
    private PontoMapa pontoEndereco;
    private ArrayList<String> empresasVinculadasIds = new ArrayList<>();

    public Cliente(String id, String nome, String login, String senha, String telefone, PontoMapa pontoEndereco) {
        this(id, nome, login, senha, telefone, pontoEndereco, gerarCodigoVinculoPadrao(), new ArrayList<>());
    }

    public Cliente(String id, String nome, String login, String senha, String telefone,
                   PontoMapa pontoEndereco, String codigoVinculo, List<String> empresasVinculadasIds) {
        super(id, nome, login, senha, PerfilUsuario.CLIENTE);
        if (pontoEndereco == null) {
            throw new IllegalArgumentException("Endereco do cliente e obrigatorio.");
        }
        this.telefone = telefone == null ? "" : telefone.trim();
        this.pontoEndereco = pontoEndereco;
        this.codigoVinculo = (codigoVinculo == null || codigoVinculo.isBlank())
                ? gerarCodigoVinculoPadrao()
                : codigoVinculo.trim().toUpperCase();

        // Copia os ids das lojas evitando repeticao na lista
        if (empresasVinculadasIds != null) {
            for (String empId : empresasVinculadasIds) {
                vincularEmpresa(empId);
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
            throw new IllegalArgumentException("Endereco do cliente nao pode ser nulo.");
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

    public ArrayList<String> getEmpresasVinculadasIds() {
        return new ArrayList<>(empresasVinculadasIds);
    }

    public boolean isVinculadoAEmpresa(String empresaId) {
        return empresaId != null && empresasVinculadasIds.contains(empresaId);
    }

    public void vincularEmpresa(String empresaId) {
        if (empresaId != null && !empresaId.isBlank()) {
            String limpo = empresaId.trim();
            if (!empresasVinculadasIds.contains(limpo)) {
                empresasVinculadasIds.add(limpo);
            }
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
