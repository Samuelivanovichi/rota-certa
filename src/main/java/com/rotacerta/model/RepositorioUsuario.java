package com.rotacerta.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Salva e carrega usuarios e pessoas autorizadas em arquivos CSV locais
public class RepositorioUsuario implements IUsuario {
    private Path diretorio;
    private Path arquivoUsuarios;
    private Path arquivoAutorizados;

    public RepositorioUsuario() {
        this(Path.of("dados_rotacerta"));
    }

    public RepositorioUsuario(Path diretorio) {
        this.diretorio = diretorio;
        this.arquivoUsuarios = diretorio.resolve("usuarios.csv");
        this.arquivoAutorizados = diretorio.resolve("pessoas_autorizadas.csv");
    }

    public boolean existeBaseSalva() {
        return Files.exists(arquivoUsuarios);
    }

    @Override
    public ArrayList<Usuario> listarTodos() {
        ArrayList<Usuario> usuarios = new ArrayList<>();
        if (!Files.exists(arquivoUsuarios)) {
            return usuarios;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivoUsuarios, StandardCharsets.UTF_8);
            for (int i = 1; i < linhas.size(); i++) {
                String linha = linhas.get(i);
                if (linha.isBlank()) continue;
                ArrayList<String> cols = lerLinhaCsv(linha);
                if (cols.size() < 9) continue;

                PerfilUsuario perfil = PerfilUsuario.valueOf(cols.get(0).trim());
                String id = cols.get(1);
                String nome = cols.get(2);
                String doc = cols.get(3);
                String tel = cols.get(4);
                String email = cols.get(5);
                String senha = cols.get(6);
                String extra1 = cols.get(7);
                String extra2 = cols.get(8);

                if (perfil == PerfilUsuario.USUARIO) {
                    usuarios.add(new Cliente(id, nome, doc, tel, email, senha, extra1));
                } else if (perfil == PerfilUsuario.EMPRESA) {
                    usuarios.add(new Empresa(id, nome, doc, tel, email, senha, extra1));
                } else {
                    boolean disp = Boolean.parseBoolean(extra2.trim());
                    usuarios.add(new Entregador(id, nome, doc, tel, email, senha, extra1, disp));
                }
            }
            carregarPessoasAutorizadas(usuarios);
        } catch (IOException e) {
            System.out.println("Erro ao ler usuarios.csv: " + e.getMessage());
        }
        return usuarios;
    }

    private void carregarPessoasAutorizadas(ArrayList<Usuario> usuarios) throws IOException {
        if (!Files.exists(arquivoAutorizados)) {
            return;
        }
        List<String> linhas = Files.readAllLines(arquivoAutorizados, StandardCharsets.UTF_8);
        for (int i = 1; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.isBlank()) continue;
            ArrayList<String> cols = lerLinhaCsv(linha);
            if (cols.size() < 6) continue;

            String clienteId = cols.get(0);
            PessoaAutorizada pa = new PessoaAutorizada(cols.get(1), cols.get(2), cols.get(3), cols.get(4), cols.get(5));
            for (Usuario u : usuarios) {
                if (u instanceof Cliente && u.getId().equals(clienteId)) {
                    ((Cliente) u).adicionarPessoaAutorizada(pa);
                    break;
                }
            }
        }
    }

    @Override
    public void salvarTodos(ArrayList<Usuario> usuarios) {
        try {
            if (!Files.exists(diretorio)) {
                Files.createDirectories(diretorio);
            }
            ArrayList<String> linhasUsuarios = new ArrayList<>();
            linhasUsuarios.add("perfil,id,nome,documento,telefone,email,senha,extra1,extra2");

            ArrayList<String> linhasAutorizados = new ArrayList<>();
            linhasAutorizados.add("clienteId,id,nome,parentesco,documento,telefone");

            for (Usuario u : usuarios) {
                String extra1 = "";
                String extra2 = "";
                if (u instanceof Cliente) {
                    Cliente cli = (Cliente) u;
                    extra1 = cli.getEndereco();
                    for (PessoaAutorizada pa : cli.getPessoasAutorizadas()) {
                        linhasAutorizados.add(String.join(",",
                                escapar(cli.getId()),
                                escapar(pa.getId()),
                                escapar(pa.getNome()),
                                escapar(pa.getParentesco()),
                                escapar(pa.getDocumento()),
                                escapar(pa.getTelefone())));
                    }
                } else if (u instanceof Empresa) {
                    extra1 = ((Empresa) u).getEndereco();
                } else if (u instanceof Entregador) {
                    Entregador ent = (Entregador) u;
                    extra1 = ent.getVeiculo();
                    extra2 = String.valueOf(ent.isDisponivel());
                }

                linhasUsuarios.add(String.join(",",
                        escapar(u.getPerfil().name()),
                        escapar(u.getId()),
                        escapar(u.getNome()),
                        escapar(u.getDocumento()),
                        escapar(u.getTelefone()),
                        escapar(u.getEmail()),
                        escapar(u.getSenha()),
                        escapar(extra1),
                        escapar(extra2)));
            }

            Files.write(arquivoUsuarios, linhasUsuarios, StandardCharsets.UTF_8);
            Files.write(arquivoAutorizados, linhasAutorizados, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("Erro ao salvar usuarios: " + e.getMessage());
        }
    }

    @Override
    public Usuario buscarPorEmail(String email) {
        if (email == null) return null;
        String limpo = email.trim();
        for (Usuario u : listarTodos()) {
            if (u.getEmail().equalsIgnoreCase(limpo)) {
                return u;
            }
        }
        return null;
    }

    @Override
    public Usuario buscarPorId(String id) {
        if (id == null) return null;
        for (Usuario u : listarTodos()) {
            if (u.getId().equals(id)) {
                return u;
            }
        }
        return null;
    }

    public static String escapar(String valor) {
        if (valor == null) return "";
        if (valor.contains(",") || valor.contains("\"") || valor.contains("\n") || valor.contains("\r")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    public static ArrayList<String> lerLinhaCsv(String linha) {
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
