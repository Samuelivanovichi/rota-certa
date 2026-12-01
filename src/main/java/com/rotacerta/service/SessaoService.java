package com.rotacerta.service;

import com.rotacerta.algorithm.GrafoConquista;
import com.rotacerta.algorithm.OtimizadorRota;
import com.rotacerta.algorithm.RoteirizadorMultiEntregador;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Usuario;

import java.util.Optional;

/**
 * Contexto central de sessão do usuário autenticado e fachada de acesso aos serviços locais.
 * Permite a troca rápida de sessão entre perfis na barra lateral sem perder o estado persistido.
 */
public final class SessaoService {

    private static SessaoService instancia;

    private final PersistenciaCsvService persistenciaService;
    private final UsuarioService usuarioService;
    private final EncomendaService encomendaService;
    private final GrafoConquista grafoConquista;
    private final OtimizadorRota otimizadorRota;
    private final RoteirizadorMultiEntregador roteirizadorMultiEntregador;

    private Usuario usuarioLogado;

    private SessaoService() {
        this.persistenciaService = new PersistenciaCsvService();
        this.usuarioService = new UsuarioService(persistenciaService);
        this.encomendaService = new EncomendaService(persistenciaService);
        this.grafoConquista = MapaConquistaData.getGrafo();
        this.otimizadorRota = new OtimizadorRota(grafoConquista);
        this.roteirizadorMultiEntregador = new RoteirizadorMultiEntregador(grafoConquista);

        this.usuarioService.carregarDoDisco();
        this.encomendaService.carregarDoDisco();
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

    public Optional<Empresa> getEmpresaLogada() {
        if (usuarioLogado instanceof Empresa empresa) {
            return Optional.of(empresa);
        }
        return Optional.empty();
    }

    public Optional<Cliente> getClienteLogado() {
        if (usuarioLogado instanceof Cliente cliente) {
            return Optional.of(cliente);
        }
        return Optional.empty();
    }

    public Optional<Entregador> getEntregadorLogado() {
        if (usuarioLogado instanceof Entregador entregador) {
            return Optional.of(entregador);
        }
        return Optional.empty();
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
