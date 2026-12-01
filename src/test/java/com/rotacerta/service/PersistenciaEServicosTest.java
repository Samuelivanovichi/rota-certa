package com.rotacerta.service;

import com.rotacerta.algorithm.RoteirizadorMultiEntregador;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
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
    void cenarioPapelariaVitoriaRecalculoFrotaEPublicacaoRotaCerta(@TempDir Path tempDir) {
        PersistenciaCsvService csv = new PersistenciaCsvService(tempDir);
        UsuarioService usuarioService = new UsuarioService(csv);
        EncomendaService encomendaService = new EncomendaService(csv);

        usuarioService.carregarCenarioDemo(encomendaService);

        assertTrue(Files.exists(tempDir.resolve("empresas.csv")));
        assertTrue(Files.exists(tempDir.resolve("clientes.csv")));
        assertTrue(Files.exists(tempDir.resolve("entregadores.csv")));
        assertTrue(Files.exists(tempDir.resolve("encomendas.csv")));

        Empresa papelaria = usuarioService.buscarEmpresaPorId("emp-1").orElseThrow();
        assertEquals("Papelaria Vitória", papelaria.getNome());
        assertEquals(25, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(3, usuarioService.listarEntregadoresDaEmpresa("emp-1").size());
        assertEquals(5, usuarioService.listarEntregadores().size());

        List<Entregador> frotaVinculada = usuarioService.listarEntregadoresDaEmpresa("emp-1");
        Entregador naoVinculado1 = usuarioService.buscarEntregadorPorId("ent-4").orElseThrow();
        Entregador naoVinculado2 = usuarioService.buscarEntregadorPorId("ent-5").orElseThrow();

        // 1. Roteirização com todos os 3 entregadores cadastrados (cap 6+6+6=18 de 21 confirmadas -> 3 excedentes)
        RoteirizadorMultiEntregador cvrp = new RoteirizadorMultiEntregador(MapaConquistaData.getGrafo());
        RoteirizadorMultiEntregador.ResultadoRoteirizacao plan3 = cvrp.calcularRotas(
                papelaria,
                encomendaService.listarPorEmpresa("emp-1"),
                frotaVinculada,
                usuarioService.getMapaClientesPorId(),
                5.89);

        assertEquals(21, plan3.getTotalConfirmadasConsideradas());
        assertEquals(3, plan3.getRotas().size());
        assertEquals(3, plan3.getEncomendasExcedentes().size());

        // 2. Retira 1 entregador e valida recálculo nos 2 restantes (cap 6+6=12 alocadas, 9 excedentes)
        List<Entregador> apenas2 = List.of(frotaVinculada.get(0), frotaVinculada.get(1));
        RoteirizadorMultiEntregador.ResultadoRoteirizacao plan2 = cvrp.calcularRotas(
                papelaria,
                encomendaService.listarPorEmpresa("emp-1"),
                apenas2,
                usuarioService.getMapaClientesPorId(),
                5.89);
        assertEquals(2, plan2.getRotas().size());
        assertEquals(9, plan2.getEncomendasExcedentes().size());

        // 3. Despacha as 18 rotas dos 3 entregadores e depois reatribui removendo 1 deles em andamento
        int despachadas = encomendaService.despacharRotas(plan3.getRotas());
        assertEquals(18, despachadas);

        List<Encomenda> emRota = new ArrayList<>();
        for (Encomenda e : encomendaService.listarPorEmpresa("emp-1")) {
            if (e.getStatus() == StatusEntrega.EM_ROTA) {
                emRota.add(e);
            }
        }
        RoteirizadorMultiEntregador.ResultadoRoteirizacao recalculoEmRota = cvrp.calcularRotasParaLista(
                papelaria, emRota, apenas2, usuarioService.getMapaClientesPorId(), 5.89);
        encomendaService.reatribuirRotasEmAndamento(
                recalculoEmRota.getRotas(), recalculoEmRota.getEncomendasExcedentes());

        assertEquals(6, encomendaService.contarEmRotaPorEntregador(apenas2.get(0).getId()));
        assertEquals(6, encomendaService.contarEmRotaPorEntregador(apenas2.get(1).getId()));
        assertEquals(0, encomendaService.contarEmRotaPorEntregador(frotaVinculada.get(2).getId()));

        // 4. Publica confirmadas pendentes no Rota Certa (3 originais + 6 que excederam = 9 confirmadas)
        List<Encomenda> confirmadasPendentes = new ArrayList<>();
        for (Encomenda e : encomendaService.listarPorEmpresa("emp-1")) {
            if (e.getStatus() == StatusEntrega.CONFIRMADA && e.getEntregadorId() == null) {
                confirmadasPendentes.add(e);
            }
        }
        assertEquals(9, confirmadasPendentes.size());
        int publicadas = encomendaService.publicarNoRotaCerta(confirmadasPendentes);
        assertEquals(9, publicadas);

        // Entregador vinculado não recebe oferta; os 2 não vinculados recebem e dividem conforme capacidade (5 + 4 = 9)
        assertTrue(encomendaService.listarEntregasPublicadasParaEntregador(apenas2.get(0)).isEmpty());

        Map<String, List<Encomenda>> ofertas1 = encomendaService.listarEntregasPublicadasParaEntregador(naoVinculado1);
        assertEquals(9, ofertas1.get("emp-1").size());
        assertEquals(5, encomendaService.aceitarEntregaPublicada("emp-1", naoVinculado1, ofertas1.get("emp-1")));

        Map<String, List<Encomenda>> ofertas2 = encomendaService.listarEntregasPublicadasParaEntregador(naoVinculado2);
        assertEquals(4, ofertas2.get("emp-1").size());
        assertEquals(4, encomendaService.aceitarEntregaPublicada("emp-1", naoVinculado2, ofertas2.get("emp-1")));
        assertTrue(encomendaService.listarEntregasPublicadasPorEmpresa().isEmpty());

        // 5. Recarregamento do disco preserva tudo
        UsuarioService usuarioReload = new UsuarioService(csv);
        EncomendaService encomendaReload = new EncomendaService(csv);
        usuarioReload.carregarDoDisco();
        encomendaReload.carregarDoDisco();

        assertEquals(25, usuarioReload.listarClientesDaEmpresa("emp-1").size());
        assertEquals(5, encomendaReload.listarPorEntregador("ent-4").size());
        assertEquals(4, encomendaReload.listarPorEntregador("ent-5").size());
    }

    @Test
    void isolamentoMultiLojaClientesEEntregadoresPorCodigo(@TempDir Path tempDir) {
        PersistenciaCsvService csv = new PersistenciaCsvService(tempDir);
        UsuarioService usuarioService = new UsuarioService(csv);
        EncomendaService encomendaService = new EncomendaService(csv);
        usuarioService.carregarCenarioDemo(encomendaService);

        Empresa loja2 = usuarioService.cadastrarEmpresa(
                "Livraria Candeias", "candeias", "123", "",
                MapaConquistaData.buscarPorIdObrigatorio(5));

        // Loja 2 começa isolada sem os clientes nem entregadores da Papelaria Vitória
        assertEquals(0, usuarioService.listarClientesDaEmpresa(loja2.getId()).size());
        assertEquals(0, usuarioService.listarEntregadoresDaEmpresa(loja2.getId()).size());

        // Vincula um cliente (CL-1001) e um entregador (ENT-1010) também à Loja 2 pelo código
        usuarioService.vincularClientePorCodigo(loja2.getId(), "CL-1001");
        usuarioService.vincularEntregadorPorCodigo(loja2.getId(), "ENT-1010");

        assertEquals(1, usuarioService.listarClientesDaEmpresa(loja2.getId()).size());
        assertEquals(1, usuarioService.listarEntregadoresDaEmpresa(loja2.getId()).size());
        assertEquals(25, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(3, usuarioService.listarEntregadoresDaEmpresa("emp-1").size());

        Entregador entNovo = usuarioService.cadastrarEntregador(
                "João Motoboy", "jmotoboy", "123", TipoVeiculo.MOTO, 41.5, 5, "#DB2777", loja2.getId());
        assertEquals(41.5, entNovo.getConsumoKmPorLitro(), 1e-6);
        assertEquals(2, usuarioService.listarEntregadoresDaEmpresa(loja2.getId()).size());
        assertEquals(3, usuarioService.listarEntregadoresDaEmpresa("emp-1").size());
    }
}
