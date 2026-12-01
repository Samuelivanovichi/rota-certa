package com.rotacerta.service;

import com.rotacerta.model.BairroConquista;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.model.TurnoEntrega;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Salva e carrega os dados do sistema em arquivos CSV na pasta dados_rotacerta/
public class PersistenciaCsvService {

    private static final String DIR_PADRAO = "dados_rotacerta";
    private static final String ARQ_EMPRESAS = "empresas.csv";
    private static final String ARQ_CLIENTES = "clientes.csv";
    private static final String ARQ_ENTREGADORES = "entregadores.csv";
    private static final String ARQ_ENCOMENDAS = "encomendas.csv";

    private Path diretorioDados;

    public PersistenciaCsvService() {
        this(Path.of(DIR_PADRAO));
    }

    public PersistenciaCsvService(Path diretorioDados) {
        if (diretorioDados == null) {
            throw new IllegalArgumentException("Diretorio de dados e obrigatorio.");
        }
        this.diretorioDados = diretorioDados;
    }

    public Path getDiretorioDados() {
        return diretorioDados;
    }

    private void garantirDiretorio() throws IOException {
        if (!Files.exists(diretorioDados)) {
            Files.createDirectories(diretorioDados);
        }
    }

    // --- Empresas ---

    public void salvarEmpresas(List<Empresa> empresas) {
        try {
            garantirDiretorio();
            ArrayList<String> linhas = new ArrayList<>();
            linhas.add("id,nome,login,senha,cnpj,endereco,bairro");
            for (Empresa emp : empresas) {
                linhas.add(String.join(",",
                        escape(emp.getId()),
                        escape(emp.getNome()),
                        escape(emp.getLogin()),
                        escape(emp.getSenha()),
                        escape(emp.getCnpj()),
                        escape(emp.getEndereco()),
                        escape(emp.getBairro().name())));
            }
            Files.write(diretorioDados.resolve(ARQ_EMPRESAS), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao salvar empresas.csv: " + e.getMessage(), e);
        }
    }

    public ArrayList<Empresa> carregarEmpresas() {
        Path arquivo = diretorioDados.resolve(ARQ_EMPRESAS);
        ArrayList<Empresa> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) {
                    continue;
                }
                ArrayList<String> cols = parseCsvLine(linha);
                if (cols.size() < 7) {
                    continue;
                }
                BairroConquista bairro = BairroConquista.valueOf(cols.get(6).trim());
                resultado.add(new Empresa(
                        cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                        cols.get(4), cols.get(5), bairro));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao carregar empresas.csv: " + e.getMessage(), e);
        }
        return resultado;
    }

    // --- Clientes ---

    public void salvarClientes(List<Cliente> clientes) {
        try {
            garantirDiretorio();
            ArrayList<String> linhas = new ArrayList<>();
            linhas.add("id,nome,login,senha,telefone,endereco,bairro,codigoVinculo,empresasVinculadas");
            for (Cliente cli : clientes) {
                linhas.add(String.join(",",
                        escape(cli.getId()),
                        escape(cli.getNome()),
                        escape(cli.getLogin()),
                        escape(cli.getSenha()),
                        escape(cli.getTelefone()),
                        escape(cli.getEndereco()),
                        escape(cli.getBairro().name()),
                        escape(cli.getCodigoVinculo()),
                        escape(String.join(";", cli.getEmpresasVinculadasIds()))));
            }
            Files.write(diretorioDados.resolve(ARQ_CLIENTES), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao salvar clientes.csv: " + e.getMessage(), e);
        }
    }

    public ArrayList<Cliente> carregarClientes() {
        Path arquivo = diretorioDados.resolve(ARQ_CLIENTES);
        ArrayList<Cliente> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) {
                    continue;
                }
                ArrayList<String> cols = parseCsvLine(linha);
                if (cols.size() < 9) {
                    continue;
                }
                BairroConquista bairro = BairroConquista.valueOf(cols.get(6).trim());
                ArrayList<String> empIds = parseListaSeparada(cols.get(8), ";");
                resultado.add(new Cliente(
                        cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                        cols.get(4), cols.get(5), bairro, cols.get(7), empIds));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao carregar clientes.csv: " + e.getMessage(), e);
        }
        return resultado;
    }

    // --- Entregadores ---

    public void salvarEntregadores(List<Entregador> entregadores) {
        try {
            garantirDiretorio();
            ArrayList<String> linhas = new ArrayList<>();
            linhas.add("id,nome,login,senha,veiculo,consumoKmPorLitro,capacidadeMaxima,disponivel,codigoVinculo,empresasVinculadas");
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
                        escape(ent.getCodigoVinculo()),
                        escape(String.join(";", ent.getEmpresasVinculadasIds()))));
            }
            Files.write(diretorioDados.resolve(ARQ_ENTREGADORES), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao salvar entregadores.csv: " + e.getMessage(), e);
        }
    }

    public ArrayList<Entregador> carregarEntregadores() {
        Path arquivo = diretorioDados.resolve(ARQ_ENTREGADORES);
        ArrayList<Entregador> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) {
                    continue;
                }
                ArrayList<String> cols = parseCsvLine(linha);
                if (cols.size() < 10) {
                    continue;
                }
                TipoVeiculo veiculo = TipoVeiculo.valueOf(cols.get(4).trim());
                double consumo = Double.parseDouble(cols.get(5).trim());
                int capacidade = Integer.parseInt(cols.get(6).trim());
                boolean disponivel = Boolean.parseBoolean(cols.get(7).trim());
                ArrayList<String> empIds = parseListaSeparada(cols.get(9), ";");
                resultado.add(new Entregador(
                        cols.get(0), cols.get(1), cols.get(2), cols.get(3),
                        veiculo, consumo, capacidade, disponivel, cols.get(8), empIds));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao carregar entregadores.csv: " + e.getMessage(), e);
        }
        return resultado;
    }

    // --- Encomendas ---

    public void salvarEncomendas(List<Encomenda> encomendas) {
        try {
            garantirDiretorio();
            ArrayList<String> linhas = new ArrayList<>();
            linhas.add("id,nome,codigoEntrega,empresaId,clienteId,entregadorId,dataPrevista,turno,status,observacao,publicadaNoRotaCerta,viagensEvitadas,tentativasFrustradas,historico");
            for (Encomenda enc : encomendas) {
                ArrayList<String> histLimpo = new ArrayList<>();
                for (String ev : enc.getHistorico()) {
                    histLimpo.add(ev.replace("|", "/"));
                }
                linhas.add(String.join(",",
                        escape(enc.getId()),
                        escape(enc.getNome()),
                        escape(enc.getCodigoEntrega()),
                        escape(enc.getEmpresaId()),
                        escape(enc.getClienteId()),
                        escape(enc.getEntregadorId() == null ? "" : enc.getEntregadorId()),
                        escape(enc.getDataPrevista().toString()),
                        escape(enc.getTurno().name()),
                        escape(enc.getStatus().name()),
                        escape(enc.getObservacaoRecebimento()),
                        String.valueOf(enc.isPublicadaNoRotaCerta()),
                        String.valueOf(enc.getViagensEvitadas()),
                        String.valueOf(enc.getTentativasFrustradas()),
                        escape(String.join("||", histLimpo))));
            }
            Files.write(diretorioDados.resolve(ARQ_ENCOMENDAS), linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao salvar encomendas.csv: " + e.getMessage(), e);
        }
    }

    public ArrayList<Encomenda> carregarEncomendas() {
        Path arquivo = diretorioDados.resolve(ARQ_ENCOMENDAS);
        ArrayList<Encomenda> resultado = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return resultado;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) {
                    continue;
                }
                ArrayList<String> cols = parseCsvLine(linha);
                if (cols.size() < 14) {
                    continue;
                }
                String entregadorId = cols.get(5).isBlank() ? null : cols.get(5);
                LocalDate dataPrevista = LocalDate.parse(cols.get(6).trim());
                TurnoEntrega turno = TurnoEntrega.valueOf(cols.get(7).trim());
                StatusEntrega status = StatusEntrega.valueOf(cols.get(8).trim());
                String obs = cols.get(9);
                boolean publicada = Boolean.parseBoolean(cols.get(10).trim());
                int evitadas = Integer.parseInt(cols.get(11).trim());
                int frustradas = Integer.parseInt(cols.get(12).trim());
                ArrayList<String> historico = parseListaSeparada(cols.get(13), "\\|\\|");

                resultado.add(new Encomenda(
                        cols.get(0), cols.get(1), cols.get(2), cols.get(3), cols.get(4),
                        entregadorId, dataPrevista, turno, status, obs,
                        publicada, evitadas, frustradas, historico));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao carregar encomendas.csv: " + e.getMessage(), e);
        }
        return resultado;
    }

    private static ArrayList<String> parseListaSeparada(String campo, String regexSeparador) {
        ArrayList<String> itens = new ArrayList<>();
        if (campo == null || campo.isBlank()) {
            return itens;
        }
        String[] partes = campo.split(regexSeparador);
        for (String parte : partes) {
            String limpo = parte.trim();
            if (!limpo.isBlank()) {
                itens.add(limpo);
            }
        }
        return itens;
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

    private static ArrayList<String> parseCsvLine(String linha) {
        ArrayList<String> campos = new ArrayList<>();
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
