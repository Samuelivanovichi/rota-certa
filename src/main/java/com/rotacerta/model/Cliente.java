package com.rotacerta.model;

import java.security.SecureRandom;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Representa um destinatário cadastrado com endereço georreferenciado no mapa de Vitória da Conquista.
 * Possui um código único de vínculo ({@code CL-XXXX}) e mantém o conjunto explícito das empresas
 * nas quais o cliente foi adicionado, garantindo isolamento entre cadastros de empresas distintas.
 */
public class Cliente extends Usuario {
    private static final SecureRandom RANDOM = new SecureRandom();

    private String telefone;
    private PontoMapa pontoEndereco;
    private String codigoVinculo;
    private final Set<String> empresasVinculadasIds = new LinkedHashSet<>();

    public Cliente(String id, String nome, String login, String senha, String telefone, PontoMapa pontoEndereco) {
        this(id, nome, login, senha, telefone, pontoEndereco, gerarCodigoVinculoPadrao(), Set.of());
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
        this.telefone = telefone == null ? "" : telefone.trim();
        this.pontoEndereco = Objects.requireNonNull(pontoEndereco, "Endereço do cliente é obrigatório");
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
        this.pontoEndereco = Objects.requireNonNull(pontoEndereco, "Endereço do cliente não pode ser nulo");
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
        return pontoEndereco.getBairro() + " • Cód. " + codigoVinculo;
    }
}
