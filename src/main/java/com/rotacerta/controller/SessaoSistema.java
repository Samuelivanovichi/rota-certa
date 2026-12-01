package com.rotacerta.controller;

import com.rotacerta.model.Usuario;

// Guarda a sessao ativa do usuario logado e os controladores compartilhados entre as telas
public class SessaoSistema {
    private static SessaoSistema instancia;

    private ControleUsuario controleUsuario;
    private ControlePedido controlePedido;
    private Usuario usuarioLogado;

    private SessaoSistema() {
        this.controleUsuario = new ControleUsuario();
        this.controlePedido = new ControlePedido();

        // na primeira execucao carrega automaticamente o cenario de demonstracao
        if (!controleUsuario.existeBaseSalva() || controleUsuario.listarTodos().isEmpty()) {
            controleUsuario.carregarDadosDemonstracao(controlePedido);
        }
    }

    public static SessaoSistema getInstance() {
        if (instancia == null) {
            instancia = new SessaoSistema();
        }
        return instancia;
    }

    public ControleUsuario getControleUsuario() {
        return controleUsuario;
    }

    public ControlePedido getControlePedido() {
        return controlePedido;
    }

    public Usuario getUsuarioLogado() {
        return usuarioLogado;
    }

    public void setUsuarioLogado(Usuario usuarioLogado) {
        this.usuarioLogado = usuarioLogado;
    }

    public void encerrarSessao() {
        this.usuarioLogado = null;
    }

    public void restaurarDemonstracao() {
        controleUsuario.carregarDadosDemonstracao(controlePedido);
    }
}
