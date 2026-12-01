package com.rotacerta.service;

import com.rotacerta.algorithm.GrafoConquista;
import com.rotacerta.algorithm.OtimizadorRota;
import com.rotacerta.algorithm.RoteirizadorMultiEntregador;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Usuario;

import java.nio.file.Files;

// Guarda o usuario que esta logado e da acesso aos servicos do sistema
public class SessaoService {

    private static SessaoService instancia;

    private PersistenciaCsvService persistenciaService;
    private UsuarioService usuarioService;
    private EncomendaService encomendaService;
    private GrafoConquista grafoConquista;
    private OtimizadorRota otimizadorRota;
    private RoteirizadorMultiEntregador roteirizadorMultiEntregador;

    private Usuario usuarioLogado;

    private SessaoService() {
        this.persistenciaService = new PersistenciaCsvService();
        this.usuarioService = new UsuarioService(persistenciaService);
        this.encomendaService = new EncomendaService(persistenciaService);
        this.grafoConquista = MapaConquistaData.getGrafo();
        this.otimizadorRota = new OtimizadorRota(grafoConquista);
        this.roteirizadorMultiEntregador = new RoteirizadorMultiEntregador(grafoConquista);

        // Na primeira execucao cria o cenario inicial pronto
        if (!Files.exists(this.persistenciaService.getDiretorioDados())) {
            this.usuarioService.carregarCenarioDemo(this.encomendaService);
        } else {
            this.usuarioService.carregarDoDisco();
            this.encomendaService.carregarDoDisco();
        }
    }

    public static synchronized SessaoService getInstance() {
        if (instancia == null) {
            instancia = new SessaoService();
        }
        return instancia;
    }

    public Usuario getUsuarioLogado() {
        return usuarioLogado;
    }

    public void setUsuarioLogado(Usuario usuario) {
        this.usuarioLogado = usuario;
    }

    public void encerrarSessao() {
        this.usuarioLogado = null;
    }

    public Empresa getEmpresaLogada() {
        if (usuarioLogado instanceof Empresa) {
            return (Empresa) usuarioLogado;
        }
        return null;
    }

    public Cliente getClienteLogado() {
        if (usuarioLogado instanceof Cliente) {
            return (Cliente) usuarioLogado;
        }
        return null;
    }

    public Entregador getEntregadorLogado() {
        if (usuarioLogado instanceof Entregador) {
            return (Entregador) usuarioLogado;
        }
        return null;
    }

    public PersistenciaCsvService getPersistenciaService() {
        return persistenciaService;
    }

    public UsuarioService getUsuarioService() {
        return usuarioService;
    }

    public EncomendaService getEncomendaService() {
        return encomendaService;
    }

    public GrafoConquista getGrafoConquista() {
        return grafoConquista;
    }

    public OtimizadorRota getOtimizadorRota() {
        return otimizadorRota;
    }

    public RoteirizadorMultiEntregador getRoteirizadorMultiEntregador() {
        return roteirizadorMultiEntregador;
    }
}
