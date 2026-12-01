package com.rotacerta.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Cliente destinatario com endereco, bairro e codigo CL-XXXX para vincular nas lojas
public class Cliente extends Usuario {
    private static final Random RANDOM = new Random();

    private String telefone, endereco, codigoVinculo;
    private BairroConquista bairro;
    private ArrayList<String> empresasVinculadasIds = new ArrayList<>();

    public Cliente(String id, String nome, String login, String senha,
                   String telefone, String endereco, BairroConquista bairro) {
        this(id, nome, login, senha, telefone, endereco, bairro, gerarCodigoVinculoPadrao(), new ArrayList<>());
    }

    public Cliente(String id, String nome, String login, String senha,
                   String telefone, String endereco, BairroConquista bairro,
                   String codigoVinculo, List<String> empresasVinculadasIds) {
        super(id, nome, login, senha, PerfilUsuario.CLIENTE);
        if (bairro == null) {
            throw new IllegalArgumentException("Bairro do cliente e obrigatorio.");
        }
        this.telefone = telefone == null ? "" : telefone.trim();
        this.endereco = (endereco == null || endereco.isBlank()) ? bairro.getNome() : endereco.trim();
        this.bairro = bairro;
        this.codigoVinculo = (codigoVinculo == null || codigoVinculo.isBlank())
                ? gerarCodigoVinculoPadrao()
                : codigoVinculo.trim().toUpperCase();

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

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public BairroConquista getBairro() {
        return bairro;
    }

    public void setBairro(BairroConquista bairro) {
        if (bairro == null) {
            throw new IllegalArgumentException("Bairro nao pode ser nulo.");
        }
        this.bairro = bairro;
    }

    public String getEnderecoCompleto() {
        return endereco + " - " + bairro.getNome() + " (CEP " + bairro.getCepBase() + ")";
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
        return bairro.getNome() + " • Cód. " + codigoVinculo;
    }
}
