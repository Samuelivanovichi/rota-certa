package com.rotacerta.service;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Serviço de persistência 100% offline em arquivos CSV locais dentro da pasta {@code dados_rotacerta/}.
 * Mantém quatro arquivos independentes: {@code empresas.csv}, {@code clientes.csv},
 * {@code entregadores.csv} e {@code encomendas.csv}.
 */
public class PersistenciaCsvService {

    private static final String DIR_PADRAO = "dados_rotacerta";
    private static final String ARQ_EMPRESAS = "empresas.csv";
    private static final String ARQ_CLIENTES = "clientes.csv";
    private static final String ARQ_ENTREGADORES = "entregadores.csv";
    private static final String ARQ_ENCOMENDAS = "encomendas.csv";

    private final Path diretorioDados;

    public PersistenciaCsvService() {
        this(Path.of(DIR_PADRAO));
    }

    public PersistenciaCsvService(Path diretorioDados) {
        this.diretorioDados = Objects.requireNonNull(diretorioDados, "Diretório de dados é obrigatório");
    }

    public Path getDiretorioDados() {
        return diretorioDados;
    }

    private void garantirDiretorio() throws IOException {
        if (!Files.exists(diretorioDados)) {
            Files.createDirectories(diretorioDados);
        }
    }

    // ==================== EMPRESAS ====================

    public void salvarEmpresas(List<Empresa> empresas) {
        try {
            garantirDiretorio();
            List<String> linhas = new ArrayList<>();
            linhas.add("id,nome,login,senha,cnpj,pontoBaseId");
            for (Empresa emp : empresas) {
                linhas.add(String.join(",",
                        escape(emp.getId()),
                        escape(emp.getNome()),
                        escape(emp.getLogin()),
                        escape(emp.getSenha()),
                        escape(emp.getCnpj()),
                        String.valueOf(emp.getPontoBase().getId())));
            }
            Files.write(diretorioDados.resolve(ARQ_EMPRESAS), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao salvar empresas.csv", e);
        }
    }

    public List<Empresa> carregarEmpresas() {
        Path arquivo = diretorioDados.resolve(ARQ_EMPRESAS);
        List<Empresa> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) continue;
                List<String> cols = parseCsvLine(linha);
                if (cols.size() < 6) continue;
                int pontoId = Integer.parseInt(cols.get(5).trim());
                PontoMapa ponto = MapaConquistaData.buscarPorIdObrigatorio(pontoId);
                resultado.add(new Empresa(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        cols.get(4),
                        ponto));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao carregar empresas.csv", e);
        }
        return resultado;
    }

    // ==================== CLIENTES ====================

    public void salvarClientes(List<Cliente> clientes) {
        try {
            garantirDiretorio();
            List<String> linhas = new ArrayList<>();
            linhas.add("id,nome,login,senha,telefone,pontoEnderecoId,codigoVinculo,empresasVinculadas");
            for (Cliente cli : clientes) {
                linhas.add(String.join(",",
                        escape(cli.getId()),
                        escape(cli.getNome()),
                        escape(cli.getLogin()),
                        escape(cli.getSenha()),
                        escape(cli.getTelefone()),
                        String.valueOf(cli.getPontoEndereco().getId()),
                        escape(cli.getCodigoVinculo()),
                        escape(String.join(";", cli.getEmpresasVinculadasIds()))));
            }
            Files.write(diretorioDados.resolve(ARQ_CLIENTES), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao salvar clientes.csv", e);
        }
    }

    public List<Cliente> carregarClientes() {
        Path arquivo = diretorioDados.resolve(ARQ_CLIENTES);
        List<Cliente> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) continue;
                List<String> cols = parseCsvLine(linha);
                if (cols.size() < 6) continue;
                int pontoId = Integer.parseInt(cols.get(5).trim());
                PontoMapa ponto = MapaConquistaData.buscarPorIdObrigatorio(pontoId);
                String codigoVinculo = cols.size() >= 7 ? cols.get(6) : null;
                Set<String> empresasVinculadas = cols.size() >= 8
                        ? parseIdSet(cols.get(7))
                        : Set.of();

                resultado.add(new Cliente(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        cols.get(4),
                        ponto,
                        codigoVinculo,
                        empresasVinculadas));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao carregar clientes.csv", e);
        }
        return resultado;
    }

    // ==================== ENTREGADORES ====================

    public void salvarEntregadores(List<Entregador> entregadores) {
        try {
            garantirDiretorio();
            List<String> linhas = new ArrayList<>();
            linhas.add("id,nome,login,senha,veiculo,consumoKmPorLitro,capacidadeMaxima,disponivel,corRotaHex,codigoVinculo,empresasVinculadas");
            for (Entregador ent : entregadores) {
                linhas.add(String.join(",",
                        escape(ent.getId()),
                        escape(ent.getNome()),
                        escape(ent.getLogin()),
                        escape(ent.getSenha()),
                        escape(ent.getVeiculo().name()),
                        String.format(Locale.ROOT, "%.2f", ent.getConsumoKmPorLitro()),
                        String.valueOf(ent.getCapacidadeMaxima()),
                        String.valueOf(ent.isDisponivel()),
                        escape(ent.getCorRotaHex()),
                        escape(ent.getCodigoVinculo()),
                        escape(String.join(";", ent.getEmpresasVinculadasIds()))));
            }
            Files.write(diretorioDados.resolve(ARQ_ENTREGADORES), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao salvar entregadores.csv", e);
        }
    }

    public List<Entregador> carregarEntregadores() {
        Path arquivo = diretorioDados.resolve(ARQ_ENTREGADORES);
        List<Entregador> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            if (linhas.isEmpty()) {
                return resultado;
            }
            boolean formatoComConsumo = linhas.get(0).contains("consumoKmPorLitro");
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) continue;
                List<String> cols = parseCsvLine(linha);
                if (cols.size() < 8) continue;

                TipoVeiculo veiculo = TipoVeiculo.valueOf(cols.get(4).trim());
                if (formatoComConsumo && cols.size() >= 10) {
                    double consumo = Double.parseDouble(cols.get(5).trim());
                    int capacidade = Integer.parseInt(cols.get(6).trim());
                    boolean disponivel = Boolean.parseBoolean(cols.get(7).trim());
                    String cor = cols.get(8);
                    String codigo = cols.get(9);
                    Set<String> empIds = cols.size() >= 11 ? parseIdSet(cols.get(10)) : Set.of();
                    resultado.add(new Entregador(
                            cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                            veiculo, consumo, capacidade, disponivel, cor, codigo, empIds));
                } else {
                    int capacidade = Integer.parseInt(cols.get(5).trim());
                    boolean disponivel = Boolean.parseBoolean(cols.get(6).trim());
                    String cor = cols.get(7);
                    String codigo = cols.size() >= 9 ? cols.get(8) : null;
                    Set<String> empIds = cols.size() >= 11 ? parseIdSet(cols.get(10))
                            : (cols.size() == 10 ? parseIdSet(cols.get(9)) : Set.of());
                    resultado.add(new Entregador(
                            cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                            veiculo, veiculo.getRendimentoKmPorLitro(),
                            capacidade, disponivel, cor, codigo, empIds));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao carregar entregadores.csv", e);
        }
        return resultado;
    }

    // ==================== ENCOMENDAS ====================

    public void salvarEncomendas(List<Encomenda> encomendas) {
        try {
            garantirDiretorio();
            List<String> linhas = new ArrayList<>();
            linhas.add("id,nome,codigoEntrega,empresaId,clienteId,entregadorId,status,publicadaNoRotaCerta");
            for (Encomenda enc : encomendas) {
                linhas.add(String.join(",",
                        escape(enc.getId()),
                        escape(enc.getNome()),
                        escape(enc.getCodigoEntrega()),
                        escape(enc.getEmpresaId()),
                        escape(enc.getClienteId()),
                        escape(enc.getEntregadorId() == null ? "" : enc.getEntregadorId()),
                        escape(enc.getStatus().name()),
                        String.valueOf(enc.isPublicadaNoRotaCerta())));
            }
            Files.write(diretorioDados.resolve(ARQ_ENCOMENDAS), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao salvar encomendas.csv", e);
        }
    }

    public List<Encomenda> carregarEncomendas() {
        Path arquivo = diretorioDados.resolve(ARQ_ENCOMENDAS);
        List<Encomenda> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) continue;
                List<String> cols = parseCsvLine(linha);
                if (cols.size() < 7) continue;
                String entregadorId = cols.get(5).isBlank() ? null : cols.get(5);
                StatusEntrega status = StatusEntrega.valueOf(cols.get(6).trim());
                boolean publicadaNoRotaCerta = cols.size() >= 8 && Boolean.parseBoolean(cols.get(7).trim());
                resultado.add(new Encomenda(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        cols.get(4),
                        entregadorId,
                        status,
                        publicadaNoRotaCerta));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao carregar encomendas.csv", e);
        }
        return resultado;
    }

    // ==================== UTILITÁRIOS CSV ====================

    private static Set<String> parseIdSet(String campo) {
        Set<String> ids = new LinkedHashSet<>();
        if (campo == null || campo.isBlank()) {
            return ids;
        }
        String[] partes = campo.split(";");
        for (String parte : partes) {
            String limpo = parte.trim();
            if (!limpo.isBlank()) {
                ids.add(limpo);
            }
        }
        return ids;
    }

    private static String escape(String valor) {
        if (valor == null) {
            return "";
        }
        boolean precisaAspas = valor.contains(",") || valor.contains("\"")
                || valor.contains("\n") || valor.contains("\r");
        if (!precisaAspas) {
            return valor;
        }
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }

    private static List<String> parseCsvLine(String linha) {
        List<String> campos = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean entreAspas = false;

        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i);
            if (entreAspas) {
                if (c == '"') {
                    if (i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                        atual.append('"');
                        i++;
                    } else {
                        entreAspas = false;
                    }
                } else {
                    atual.append(c);
                }
            } else {
                if (c == '"') {
                    entreAspas = true;
                } else if (c == ',') {
                    campos.add(atual.toString());
                    atual.setLength(0);
                } else {
                    atual.append(c);
                }
            }
        }
        campos.add(atual.toString());
        return campos;
    }
}
