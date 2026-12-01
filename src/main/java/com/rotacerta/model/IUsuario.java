package com.rotacerta.model;

import java.util.ArrayList;

public interface IUsuario {
    public ArrayList<Usuario> listarTodos();
    public void salvarTodos(ArrayList<Usuario> usuarios);
    public Usuario buscarPorEmail(String email);
    public Usuario buscarPorId(String id);
}
