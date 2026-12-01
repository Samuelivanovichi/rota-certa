package com.rotacerta.model;

import java.util.ArrayList;

public interface IPedido {
    public ArrayList<Pedido> listarTodos();
    public void salvarTodos(ArrayList<Pedido> pedidos);
    public Pedido buscarPorId(String id);
}
