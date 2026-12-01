package com.rotacerta.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Salva e carrega pedidos, reagendamentos, motivos de falha e historico em pedidos.csv
public class RepositorioPedido implements IPedido {
    private Path diretorio;
    private Path arquivoPedidos;

    public RepositorioPedido() {
        this(Path.of("dados_rotacerta"));
    }

    public RepositorioPedido(Path diretorio) {
        this.diretorio = diretorio;
        this.arquivoPedidos = diretorio.resolve("pedidos.csv");
    }

    @Override
    public ArrayList<Pedido> listarTodos() {
        ArrayList<Pedido> pedidos = new ArrayList<>();
        if (!Files.exists(arquivoPedidos)) {
            return pedidos;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivoPedidos, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) continue;
                ArrayList<String> cols = RepositorioUsuario.lerLinhaCsv(linha);
                if (cols.size() < 18) continue;

                String id = cols.get(0);
                String desc = cols.get(1);
                String codigo = cols.get(2);
                String empId = cols.get(3);
                String cliId = cols.get(4);
                String entId = cols.get(5).isBlank() ? null : cols.get(5);
                String end = cols.get(6);
                LocalDate dataCad = LocalDate.parse(cols.get(7).trim());
                LocalDate dataPrev = LocalDate.parse(cols.get(8).trim());
                String horaPrev = cols.get(9);
                StatusPedido status = StatusPedido.valueOf(cols.get(10).trim());

                Pedido p = new Pedido(id, desc, codigo, empId, cliId, entId, end, dataCad, dataPrev, horaPrev, status);
                if (!cols.get(11).isBlank()) {
                    p.setDataSugerida(LocalDate.parse(cols.get(11).trim()));
                }
                p.setHorarioSugerido(cols.get(12));
                p.setMotivoReagendamento(cols.get(13));
                p.setRecebidoPor(cols.get(14));
                p.setFoiReagendado(Boolean.parseBoolean(cols.get(15).trim()));

                for (String m : separarLista(cols.get(16))) {
                    p.adicionarMotivoInsucesso(m);
                }
                p.adicionarHistoricoDireto(separarLista(cols.get(17)));
                pedidos.add(p);
            }
        } catch (IOException e) {
            System.out.println("Erro ao ler pedidos.csv: " + e.getMessage());
        }
        return pedidos;
    }

    @Override
    public void salvarTodos(ArrayList<Pedido> pedidos) {
        try {
            if (!Files.exists(diretorio)) {
                Files.createDirectories(diretorio);
            }
            ArrayList<String> linhas = new ArrayList<>();
            linhas.add("id,descricao,codigoConfirmacao,empresaId,clienteId,entregadorId,endereco,dataCadastro,dataPrevista,horarioPrevisto,status,dataSugerida,horarioSugerido,motivoReagendamento,recebidoPor,foiReagendado,motivosInsucesso,historico");

            for (Pedido p : pedidos) {
                linhas.add(String.join(",",
                        RepositorioUsuario.escapar(p.getId()),
                        RepositorioUsuario.escapar(p.getDescricao()),
                        RepositorioUsuario.escapar(p.getCodigoConfirmacao()),
                        RepositorioUsuario.escapar(p.getEmpresaId()),
                        RepositorioUsuario.escapar(p.getClienteId()),
                        RepositorioUsuario.escapar(p.getEntregadorId() == null ? "" : p.getEntregadorId()),
                        RepositorioUsuario.escapar(p.getEnderecoEntrega()),
                        RepositorioUsuario.escapar(p.getDataCadastro().toString()),
                        RepositorioUsuario.escapar(p.getDataPrevista().toString()),
                        RepositorioUsuario.escapar(p.getHorarioPrevisto()),
                        RepositorioUsuario.escapar(p.getStatus().name()),
                        RepositorioUsuario.escapar(p.getDataSugerida() == null ? "" : p.getDataSugerida().toString()),
                        RepositorioUsuario.escapar(p.getHorarioSugerido()),
                        RepositorioUsuario.escapar(p.getMotivoReagendamento()),
                        RepositorioUsuario.escapar(p.getRecebidoPor()),
                        String.valueOf(p.isFoiReagendado()),
                        RepositorioUsuario.escapar(juntarLista(p.getMotivosInsucesso())),
                        RepositorioUsuario.escapar(juntarLista(p.getHistorico()))));
            }
            Files.write(arquivoPedidos, linhas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("Erro ao salvar pedidos.csv: " + e.getMessage());
        }
    }

    @Override
    public Pedido buscarPorId(String id) {
        if (id == null) return null;
        for (Pedido p : listarTodos()) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    private String juntarLista(ArrayList<String> lista) {
        ArrayList<String> limpos = new ArrayList<>();
        for (String item : lista) {
            if (item != null && !item.isBlank()) {
                limpos.add(item.replace("|", "/"));
            }
        }
        return String.join("||", limpos);
    }

    private ArrayList<String> separarLista(String texto) {
        ArrayList<String> itens = new ArrayList<>();
        if (texto == null || texto.isBlank()) {
            return itens;
        }
        String[] partes = texto.split("\\|\\|");
        for (String parte : partes) {
            if (!parte.isBlank()) {
                itens.add(parte.trim());
            }
        }
        return itens;
    }
}
