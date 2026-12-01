package com.rotacerta.service;

import com.rotacerta.algorithm.RoteirizadorMultiEntregador;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PersistenciaEServicosTest {

    @Test
    void cenarioVitoriaEKalungaAgregacaoClientesERecalculoTotal(@TempDir Path tempDir) {
        PersistenciaCsvService csv = new PersistenciaCsvService(tempDir);
        UsuarioService usuarioService = new UsuarioService(csv);
        EncomendaService encomendaService = new EncomendaService(csv);

        usuarioService.carregarCenarioDemo(encomendaService);

        assertTrue(Files.exists(tempDir.resolve("empresas.csv")));
        assertTrue(Files.exists(tempDir.resolve("clientes.csv")));
        assertTrue(Files.exists(tempDir.resolve("entregadores.csv")));
        assertTrue(Files.exists(tempDir.resolve("encomendas.csv")));

        Empresa vitoria = usuarioService.buscarEmpresaPorId("emp-1").orElseThrow();
        Empresa kalunga = usuarioService.buscarEmpresaPorId("emp-2").orElseThrow();
        assertEquals("Papelaria Vitória", vitoria.getNome());
        assertEquals("Papelaria Kalunga", kalunga.getNome());
        assertEquals(1, vitoria.getPontoBase().getId());
        assertEquals(3, kalunga.getPontoBase().getId());

        // 5 entregadores: 2 na Vitória, 2 na Kalunga e 1 por fora sem vínculo
        assertEquals(5, usuarioService.listarEntregadores().size());
        assertEquals(2, usuarioService.listarEntregadoresDaEmpresa("emp-1").size());
        assertEquals(2, usuarioService.listarEntregadoresDaEmpresa("emp-2").size());

        // Clientes: 12 ao todo (Kalunga = 4 exclusivos + 2 das duas = 6; Vitória = 2 exclusivos + 2 das duas = 4; 4 sem vínculo)
        assertEquals(12, usuarioService.listarClientes().size());
        assertEquals(4, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(6, usuarioService.listarClientesDaEmpresa("emp-2").size());

        // Clientes cli-7 e cli-8 possuem pedidos nas DUAS papelarias
        assertEquals(2, encomendaService.listarPorCliente("cli-7").size());
        assertEquals(2, encomendaService.listarPorCliente("cli-8").size());

        // Adiciona cliente sem vínculo (CL-1009) por código somente na Vitória
        usuarioService.vincularClientePorCodigo("emp-1", "CL-1009");
        assertEquals(5, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(6, usuarioService.listarClientesDaEmpresa("emp-2").size());

        // Kalunga calcula rotas com os 2 entregadores (6 pedidos divididos entre 2)
        RoteirizadorMultiEntregador cvrp = new RoteirizadorMultiEntregador(MapaConquistaData.getGrafo());
        List<Entregador> frotaKalunga = usuarioService.listarEntregadoresDaEmpresa("emp-2");
        List<Encomenda> pedidosKalunga = encomendaService.listarPorEmpresa("emp-2");

        RoteirizadorMultiEntregador.ResultadoRoteirizacao planKalunga2 = cvrp.calcularRotas(
                kalunga, pedidosKalunga, frotaKalunga, usuarioService.getMapaClientesPorId(), 5.89);
        assertEquals(2, planKalunga2.getRotas().size());
        assertEquals(0, planKalunga2.getEncomendasExcedentes().size());

        // Ao retirar um entregador da rota (cobrirTodas = true), o outro absorve TODOS os 6 pedidos
        List<Entregador> apenasUmKalunga = List.of(frotaKalunga.get(0));
        RoteirizadorMultiEntregador.ResultadoRoteirizacao recalculo1 = cvrp.calcularRotasParaLista(
                kalunga, pedidosKalunga, apenasUmKalunga, usuarioService.getMapaClientesPorId(), 5.89, true);
        assertEquals(1, recalculo1.getRotas().size());
        assertEquals(6, recalculo1.getRotas().get(0).getEncomendasOrdenadas().size());
        assertEquals(0, recalculo1.getEncomendasExcedentes().size());

        // Mesmo quando a capacidade cadastrada for menor (ex: cap 2), remover o colega faz o restante cobrir tudo
        Entregador pequeno = new Entregador("ent-x", "Moto Pequena", "mp", "123",
                com.rotacerta.model.TipoVeiculo.MOTO, 35.0, 2, true, "#2563EB", "ENT-9999", List.of("emp-2"));
        RoteirizadorMultiEntregador.ResultadoRoteirizacao recalculoAcimaCap = cvrp.calcularRotasParaLista(
                kalunga, pedidosKalunga, List.of(pequeno), usuarioService.getMapaClientesPorId(), 5.89, true);
        assertEquals(1, recalculoAcimaCap.getRotas().size());
        assertEquals(6, recalculoAcimaCap.getRotas().get(0).getEncomendasOrdenadas().size());

        // Se publicar pedidos da Vitória no Rota Certa, apenas o entregador externo (ent-5) recebe
        List<Encomenda> confirmadasVitoria = new ArrayList<>();
        for (Encomenda e : encomendaService.listarPorEmpresa("emp-1")) {
            if (e.getStatus() == StatusEntrega.CONFIRMADA) {
                confirmadasVitoria.add(e);
            }
        }
        assertEquals(4, encomendaService.publicarNoRotaCerta(confirmadasVitoria));

        Entregador externo = usuarioService.buscarEntregadorPorId("ent-5").orElseThrow();
        Entregador daKalunga = usuarioService.buscarEntregadorPorId("ent-3").orElseThrow();
        Entregador daVitoria = usuarioService.buscarEntregadorPorId("ent-1").orElseThrow();

        Map<String, List<Encomenda>> ofertasExterno = encomendaService.listarEntregasPublicadasParaEntregador(externo);
        Map<String, List<Encomenda>> ofertasKalunga = encomendaService.listarEntregasPublicadasParaEntregador(daKalunga);
        Map<String, List<Encomenda>> ofertasVitoria = encomendaService.listarEntregasPublicadasParaEntregador(daVitoria);

        assertEquals(4, ofertasExterno.get("emp-1").size());
        assertEquals(4, ofertasKalunga.get("emp-1").size());
        assertFalse(ofertasVitoria.containsKey("emp-1"));

        // Externo aceita as 4 entregas e recarregamento do CSV preserva tudo
        assertEquals(4, encomendaService.aceitarEntregaPublicada("emp-1", externo, ofertasExterno.get("emp-1")));

        UsuarioService usuarioReload = new UsuarioService(csv);
        EncomendaService encomendaReload = new EncomendaService(csv);
        usuarioReload.carregarDoDisco();
        encomendaReload.carregarDoDisco();

        assertEquals(5, usuarioReload.listarClientesDaEmpresa("emp-1").size());
        assertEquals(4, encomendaReload.listarPorEntregador("ent-5").size());
    }
}
