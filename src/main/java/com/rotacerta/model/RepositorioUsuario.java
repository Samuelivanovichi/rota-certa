package com.rotacerta.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;

// Salva e carrega usuarios em arquivo serializado (.ser), no mesmo modelo do projeto da clinica
public class RepositorioUsuario implements IUsuario {
    private File arquivo;

    public RepositorioUsuario() {
        this(Path.of("dados_rotacerta"));
    }

    public RepositorioUsuario(Path pasta) {
        File dir = pasta.toFile();
        if (!dir.exists()) dir.mkdirs();
        this.arquivo = new File(dir, "usuarios.ser");
    }

    public boolean existeBaseSalva() {
        return arquivo.exists() && arquivo.length() > 0;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ArrayList<Usuario> listarTodos() {
        ArrayList<Usuario> lista = new ArrayList<>();
        if (!existeBaseSalva()) return lista;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(arquivo))) {
            Object obj = in.readObject();
            if (obj instanceof ArrayList<?>) {
                lista = (ArrayList<Usuario>) obj;
            }
        } catch (Exception e) {
            System.out.println("Erro ao ler usuarios.ser: " + e.getMessage());
        }
        return lista;
    }

    @Override
    public void salvarTodos(ArrayList<Usuario> usuarios) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(arquivo, false))) {
            out.writeObject(usuarios);
        } catch (Exception e) {
            System.out.println("Erro ao salvar usuarios.ser: " + e.getMessage());
        }
    }

    @Override
    public Usuario buscarPorEmail(String email) {
        for (Usuario u : listarTodos()) {
            if (u.getEmail().equalsIgnoreCase(email)) return u;
        }
        return null;
    }

    @Override
    public Usuario buscarPorId(String id) {
        for (Usuario u : listarTodos()) {
            if (u.getId().equals(id)) return u;
        }
        return null;
    }
}
