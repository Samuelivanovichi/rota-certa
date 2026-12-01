package com.rotacerta.service;

import com.rotacerta.algorithm.RoteirizadorMultiEntregador;
import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.service.EncomendaService.OfertaLoja;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class PersistenciaEServicosTest {

    private OfertaLoja acharOferta(ArrayList<OfertaLoja> ofertas, String empresaId) {
        for (OfertaLoja of : ofertas) {
            if (of.getEmpresaId().equals(empresaId)) {
                return of;
            }
        }
        return null;
    }

    @Test
    void cenarioVitoriaEKalungaAgregacaoClientesERecalculoTotal(@TempDir Path tempDir) throws Exception {
        PersistenciaCsvService csv = new PersistenciaCsvService(tempDir);
        UsuarioService usuarioService = new UsuarioService(csv);
        EncomendaService encomendaService = new EncomendaService(csv);

        usuarioService.carregarCenarioDemo(encomendaService);

        assertTrue(Files.exists(tempDir.resolve("empresas.csv")));
        assertTrue(Files.exists(tempDir.resolve("clientes.csv")));
        assertTrue(Files.exists(tempDir.resolve("entregadores.csv")));
        assertTrue(Files.exists(tempDir.resolve("encomendas.csv")));

        Empresa vitoria = usuarioService.buscarEmpresaPorId("emp-1");
        Empresa kalunga = usuarioService.buscarEmpresaPorId("emp-2");
        assertNotNull(vitoria);
        assertNotNull(kalunga);
        assertEquals("Papelaria Vitória", vitoria.getNome());
        assertEquals("Papelaria Kalunga", kalunga.getNome());

        // Testa excecoes de login e vinculo duplicado
        assertThrows(UsuarioNaoEncontradoException.class, () -> usuarioService.autenticar("naoexiste", "123"));
        assertThrows(SenhaIncorretaException.class, () -> usuarioService.autenticar("vitoria", "errada"));
        assertThrows(CadastroDuplicadoException.class, () -> usuarioService.vincularClientePorCodigo("emp-2", "CL-1001"));

        // 5 entregadores e 12 clientes
        assertEquals(5, usuarioService.listarEntregadores().size());
        assertEquals(2, usuarioService.listarEntregadoresDaEmpresa("emp-1").size());
        assertEquals(2, usuarioService.listarEntregadoresDaEmpresa("emp-2").size());

        assertEquals(12, usuarioService.listarClientes().size());
        assertEquals(4, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(6, usuarioService.listarClientesDaEmpresa("emp-2").size());

        assertEquals(2, encomendaService.listarPorCliente("cli-7").size());
        assertEquals(2, encomendaService.listarPorCliente("cli-8").size());

        // Adiciona cliente sem vinculo (CL-1009) por codigo somente na Vitoria
        usuarioService.vincularClientePorCodigo("emp-1", "CL-1009");
        assertEquals(5, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(6, usuarioService.listarClientesDaEmpresa("emp-2").size());

        // Kalunga calcula rotas com os 2 entregadores (6 pedidos divididos entre 2)
        RoteirizadorMultiEntregador roteirizador = new RoteirizadorMultiEntregador(MapaConquistaData.getGrafo());
        ArrayList<Entregador> frotaKalunga = usuarioService.listarEntregadoresDaEmpresa("emp-2");
        ArrayList<Encomenda> pedidosKalunga = encomendaService.listarPorEmpresa("emp-2");

        RoteirizadorMultiEntregador.ResultadoRoteirizacao planKalunga2 = roteirizador.calcularRotas(
                kalunga, pedidosKalunga, frotaKalunga, usuarioService.listarClientes(), 5.89);
        assertEquals(2, planKalunga2.getRotas().size());
        assertEquals(0, planKalunga2.getEncomendasExcedentes().size());

        // Ao retirar um entregador da rota (cobrirTodas = true), o outro absorve todos os 6 pedidos
        ArrayList<Entregador> apenasUmKalunga = new ArrayList<>();
        apenasUmKalunga.add(frotaKalunga.get(0));
        RoteirizadorMultiEntregador.ResultadoRoteirizacao recalculo1 = roteirizador.calcularRotasParaLista(
                kalunga, pedidosKalunga, apenasUmKalunga, usuarioService.listarClientes(), 5.89, true);
        assertEquals(1, recalculo1.getRotas().size());
        assertEquals(6, recalculo1.getRotas().get(0).getEncomendasOrdenadas().size());
        assertEquals(0, recalculo1.getEncomendasExcedentes().size());

        // Mesmo quando a capacidade for menor, remover o colega faz o restante cobrir tudo
        ArrayList<String> empKalungaLista = new ArrayList<>();
        empKalungaLista.add("emp-2");
        Entregador pequeno = new Entregador("ent-x", "Moto Pequena", "mp", "123",
                TipoVeiculo.MOTO, 35.0, 2, true, "#2563EB", "ENT-9999", empKalungaLista);
        ArrayList<Entregador> listaPequeno = new ArrayList<>();
        listaPequeno.add(pequeno);
        RoteirizadorMultiEntregador.ResultadoRoteirizacao recalculoAcimaCap = roteirizador.calcularRotasParaLista(
                kalunga, pedidosKalunga, listaPequeno, usuarioService.listarClientes(), 5.89, true);
        assertEquals(1, recalculoAcimaCap.getRotas().size());
        assertEquals(6, recalculoAcimaCap.getRotas().get(0).getEncomendasOrdenadas().size());

        // Publica pedidos da Vitoria no Rota Certa
        ArrayList<Encomenda> confirmadasVitoria = new ArrayList<>();
        for (Encomenda e : encomendaService.listarPorEmpresa("emp-1")) {
            if (e.getStatus() == StatusEntrega.CONFIRMADA) {
                confirmadasVitoria.add(e);
            }
        }
        assertEquals(4, encomendaService.publicarNoRotaCerta(confirmadasVitoria));

        Entregador externo = usuarioService.buscarEntregadorPorId("ent-5");
        Entregador daKalunga = usuarioService.buscarEntregadorPorId("ent-3");
        Entregador daVitoria = usuarioService.buscarEntregadorPorId("ent-1");

        ArrayList<OfertaLoja> ofertasExterno = encomendaService.listarEntregasPublicadasParaEntregador(externo);
        ArrayList<OfertaLoja> ofertasKalunga = encomendaService.listarEntregasPublicadasParaEntregador(daKalunga);
        ArrayList<OfertaLoja> ofertasVitoria = encomendaService.listarEntregasPublicadasParaEntregador(daVitoria);

        assertEquals(4, acharOferta(ofertasExterno, "emp-1").getEncomendas().size());
        assertEquals(4, acharOferta(ofertasKalunga, "emp-1").getEncomendas().size());
        assertNull(acharOferta(ofertasVitoria, "emp-1"));

        // Externo aceita as 4 entregas e recarregamento do CSV preserva tudo
        assertEquals(4, encomendaService.aceitarEntregaPublicada("emp-1", externo,
                acharOferta(ofertasExterno, "emp-1").getEncomendas()));

        UsuarioService usuarioReload = new UsuarioService(csv);
        EncomendaService encomendaReload = new EncomendaService(csv);
        usuarioReload.carregarDoDisco();
        encomendaReload.carregarDoDisco();

        assertEquals(5, usuarioReload.listarClientesDaEmpresa("emp-1").size());
        assertEquals(4, encomendaReload.listarPorEntregador("ent-5").size());
    }
}
