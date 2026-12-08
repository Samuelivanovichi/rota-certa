package com.rotacerta.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;

public class RepositorioPedido implements IPedido {
    private final File arquivo;

    public RepositorioPedido() {
        this(Path.of("dados_rotacerta"));
    }

    public RepositorioPedido(Path pasta) {
        File diretorio = pasta.toFile();
        if (!diretorio.exists()) diretorio.mkdirs();
        this.arquivo = new File(diretorio, "pedidos.ser");
    }

    @Override
    @SuppressWarnings("unchecked")
    public ArrayList<Pedido> listarTodos() {
        ArrayList<Pedido> lista = new ArrayList<>();
        if (!arquivo.exists() || arquivo.length() == 0) return lista;
        try (ObjectInputStream entrada = new ObjectInputStream(new FileInputStream(arquivo))) {
            Object dados = entrada.readObject();
            if (dados instanceof ArrayList<?>) {
                lista = (ArrayList<Pedido>) dados;
            }
        } catch (Exception erro) {
            throw new PersistenciaException("Erro ao ler pedidos.ser: " + erro.getMessage(), erro);
        }
        return lista;
    }

    @Override
    public void salvarTodos(ArrayList<Pedido> pedidos) {
        try (ObjectOutputStream saida = new ObjectOutputStream(new FileOutputStream(arquivo, false))) {
            saida.writeObject(pedidos);
        } catch (Exception erro) {
            throw new PersistenciaException("Erro ao salvar pedidos.ser: " + erro.getMessage(), erro);
        }
    }

    @Override
    public Pedido buscarPorId(String id) {
        if (id == null) return null;
        for (Pedido pedido : listarTodos()) {
            if (pedido.getId().equals(id)) return pedido;
        }
        return null;
    }
}