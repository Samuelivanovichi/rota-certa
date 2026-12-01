package com.rotacerta.service;

import com.rotacerta.algorithm.GrafoConquista;
import com.rotacerta.algorithm.OtimizadorRota;
import com.rotacerta.algorithm.RoteirizadorMultiEntregador;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Usuario;

import java.nio.file.Files;
import java.util.Optional;

/**
 * Classe que guarda o usuário logado e dá acesso aos serviços principais do programa.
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

    public Optional<Empresa> getEmpresaLogada() {
        if (usuarioLogado instanceof Empresa) {
            return Optional.of((Empresa) usuarioLogado);
        }
        return Optional.empty();
    }

    public Optional<Cliente> getClienteLogado() {
        if (usuarioLogado instanceof Cliente) {
            return Optional.of((Cliente) usuarioLogado);
        }
        return Optional.empty();
    }

    public Optional<Entregador> getEntregadorLogado() {
        if (usuarioLogado instanceof Entregador) {
            return Optional.of((Entregador) usuarioLogado);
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
