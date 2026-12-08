package com.rotacerta.model;

import java.util.ArrayList;

public interface IUsuario {
    ArrayList<Usuario> listarTodos();
    void salvarTodos(ArrayList<Usuario> usuarios);
    Usuario buscarPorEmail(String email);
    Usuario buscarPorId(String id);
    boolean existeBaseSalva();
}