package com.rotacerta.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;

// Salva e carrega pedidos em arquivo serializado (.ser)
public class RepositorioPedido implements IPedido {
    private File arquivo;

    public RepositorioPedido() {
        this(Path.of("dados_rotacerta"));
    }

    public RepositorioPedido(Path pasta) {
        File dir = pasta.toFile();
        if (!dir.exists()) dir.mkdirs();
        this.arquivo = new File(dir, "pedidos.ser");
    }

    @Override
    @SuppressWarnings("unchecked")
    public ArrayList<Pedido> listarTodos() {
        ArrayList<Pedido> lista = new ArrayList<>();
        if (!arquivo.exists() || arquivo.length() == 0) return lista;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(arquivo))) {
            Object obj = in.readObject();
            if (obj instanceof ArrayList<?>) {
                lista = (ArrayList<Pedido>) obj;
            }
        } catch (Exception e) {
            System.out.println("Erro ao ler pedidos.ser: " + e.getMessage());
        }
        return lista;
    }

    @Override
    public void salvarTodos(ArrayList<Pedido> pedidos) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(arquivo, false))) {
            out.writeObject(pedidos);
        } catch (Exception e) {
            System.out.println("Erro ao salvar pedidos.ser: " + e.getMessage());
        }
    }

    @Override
    public Pedido buscarPorId(String id) {
        for (Pedido p : listarTodos()) {
            if (p.getId().equals(id)) return p;
        }
        return null;
    }
}
