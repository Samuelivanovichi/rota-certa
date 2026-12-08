package com.rotacerta.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;

public class RepositorioUsuario implements IUsuario {
    private final File arquivo;

    public RepositorioUsuario() {
        this(Path.of("dados_rotacerta"));
    }

    public RepositorioUsuario(Path pasta) {
        File diretorio = pasta.toFile();
        if (!diretorio.exists()) diretorio.mkdirs();
        this.arquivo = new File(diretorio, "usuarios.ser");
    }

    @Override
    public boolean existeBaseSalva() {
        return arquivo.exists() && arquivo.length() > 0;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ArrayList<Usuario> listarTodos() {
        ArrayList<Usuario> lista = new ArrayList<>();
        if (!existeBaseSalva()) return lista;
        try (ObjectInputStream entrada = new ObjectInputStream(new FileInputStream(arquivo))) {
            Object dados = entrada.readObject();
            if (dados instanceof ArrayList<?>) {
                lista = (ArrayList<Usuario>) dados;
            }
        } catch (Exception erro) {
            throw new PersistenciaException("Erro ao ler usuarios.ser: " + erro.getMessage(), erro);
        }
        return lista;
    }

    @Override
    public void salvarTodos(ArrayList<Usuario> usuarios) {
        try (ObjectOutputStream saida = new ObjectOutputStream(new FileOutputStream(arquivo, false))) {
            saida.writeObject(usuarios);
        } catch (Exception erro) {
            throw new PersistenciaException("Erro ao salvar usuarios.ser: " + erro.getMessage(), erro);
        }
    }

    @Override
    public Usuario buscarPorEmail(String email) {
        if (email == null) return null;
        for (Usuario usuario : listarTodos()) {
            if (usuario.getEmail().equalsIgnoreCase(email.trim())) return usuario;
        }
        return null;
    }

    @Override
    public Usuario buscarPorId(String id) {
        if (id == null) return null;
        for (Usuario usuario : listarTodos()) {
            if (usuario.getId().equals(id)) return usuario;
        }
        return null;
    }
}