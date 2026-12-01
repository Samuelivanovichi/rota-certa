package com.rotacerta.algorithm;

import com.rotacerta.model.Aresta;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.RotaEntregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.service.MapaConquistaData;
import com.rotacerta.view.PaletaCoresRota;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class GrafoEAlgoritmosTest {

    @Test
    void grafoDeVitoriaDaConquistaDeveConterMalhaRealEnderecosECep() {
        GrafoConquista grafo = MapaConquistaData.getGrafo();
        assertTrue(grafo.getQuantidadePontos() > 5000, "Malha real OSM deve conter milhares de nós viários");
        assertTrue(grafo.isConexo(), "Grafo viário completo deve ser 100% conexo");
        assertFalse(MapaConquistaData.getAreasMapa().isEmpty(), "Deve conter parques e Lagoa das Bateias");
        int qtdPontosSelecao = MapaConquistaData.getPontosOrdenados().size();
        assertTrue(qtdPontosSelecao >= 140 && qtdPontosSelecao <= 210,
                "Deve oferecer boa quantidade de pontos bem distribuídos para entregas certinhas (atual: " + qtdPontosSelecao + ")");
        assertEquals(5, PaletaCoresRota.CORES.size(), "Deve oferecer exatamente 5 cores para entregadores");

        for (PontoMapa p : grafo.getPontos()) {
            assertTrue(p.getLat() >= -14.905 && p.getLat() <= -14.815,
                    "Latitude fora do intervalo em " + p.getNome() + ": " + p.getLat());
            assertTrue(p.getLon() >= -40.895 && p.getLon() <= -40.795,
                    "Longitude fora do intervalo em " + p.getNome() + ": " + p.getLon());
        }

        List<String> nomesObrigatorios = List.of(
                "Centro (Praça Tancredo Neves)", "Av. Olívia Flores", "Boulevard Shopping",
                "UESB", "Candeias", "Recreio", "Av. Bartolomeu de Gusmão",
                "Av. Juracy Magalhães", "Shopping Conquista Sul", "Felícia", "Boa Vista",
                "Urbis VI", "Primavera", "Alto Maron", "Guarani", "Bairro Brasil",
                "Praça Mármore Neto", "Av. Brumado", "Patagônia", "Ibirapuera", "Kadija",
                "Jurema", "Lagoa das Bateias", "Av. Integração (BR-116)", "Zabelê",
                "Miro Cairo", "Campinhos", "Universidade", "Espírito Santo",
                "São Vicente", "Cruzeiro", "Pedrinhas"
        );
        Set<String> nomesNoGrafo = MapaConquistaData.getPontosPrincipais().stream()
                .map(PontoMapa::getNome)
                .collect(Collectors.toSet());

        for (String obrigatorio : nomesObrigatorios) {
            assertTrue(nomesNoGrafo.contains(obrigatorio), "Nó obrigatório ausente: " + obrigatorio);
        }

        assertFalse(MapaConquistaData.buscarPontos("45028").isEmpty(), "Busca por CEP deve retornar pontos");
        assertFalse(MapaConquistaData.buscarPontos("Olivia").isEmpty(), "Busca por rua deve ignorar acentos");
    }

    @Test
    void algoritmoAStarDeveEncontrarMenorCaminhoPelasRuasReaisComGeometria() {
        GrafoConquista grafo = MapaConquistaData.getGrafo();
        AlgoritmoAStar aStar = new AlgoritmoAStar(grafo);

        PontoMapa miroCairo = MapaConquistaData.buscarPorIdObrigatorio(26);
        PontoMapa uesb = MapaConquistaData.buscarPorIdObrigatorio(4);

        AlgoritmoAStar.ResultadoCaminho res = aStar.calcularMenorCaminho(miroCairo, uesb);
        assertTrue(res.getNos().size() > 15);
        assertEquals(miroCairo, res.getNos().get(0));
        assertEquals(uesb, res.getNos().get(res.getNos().size() - 1));

        Aresta primeiroTrecho = grafo.buscarMenorArestaEntre(
                res.getNos().get(0).getId(), res.getNos().get(1).getId()).orElseThrow();
        assertTrue(primeiroTrecho.getGeometriaLatLon().length >= 4);

        double distDireta = GrafoConquista.calcularHaversineKm(miroCairo, uesb);
        assertTrue(res.getDistanciaKm() >= distDireta * GrafoConquista.FATOR_VIARIO - 1e-6);

        AlgoritmoAStar.ResultadoCaminho mesmo = aStar.calcularMenorCaminho(uesb, uesb);
        assertEquals(0.0, mesmo.getDistanciaKm(), 1e-9);
        assertEquals(1, mesmo.getNos().size());
    }

    @Test
    void otimizadorRotaDeveUsarConsumoIndividualDoVeiculoEVelocidadeFixaDoTipo() {
        GrafoConquista grafo = MapaConquistaData.getGrafo();
        OtimizadorRota otimizador = new OtimizadorRota(grafo);

        PontoMapa baseCentro = MapaConquistaData.buscarPorIdObrigatorio(1);
        Empresa emp = new Empresa("emp-1", "Loja Centro", "centro", "123", "", baseCentro);

        Entregador motoEconomica = new Entregador("ent-1", "Moto 45", "m45", "1",
                TipoVeiculo.MOTO, 45.0, 5, true, "#2563EB", "ENT-1111", Set.of("emp-1"));
        Entregador motoBeberrona = new Entregador("ent-2", "Moto 25", "m25", "1",
                TipoVeiculo.MOTO, 25.0, 5, true, "#15803D", "ENT-2222", Set.of("emp-1"));
        Entregador bike = new Entregador("ent-b", "Bike Eco", "bike", "123",
                TipoVeiculo.BICICLETA, 5, true, "#EA580C");

        Cliente c1 = new Cliente("c1", "Cli 1", "c1", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(4));
        Cliente c2 = new Cliente("c2", "Cli 2", "c2", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(26));
        Cliente c3 = new Cliente("c3", "Cli 3", "c3", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(5));
        Cliente c4 = new Cliente("c4", "Cli 4", "c4", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(25));

        List<Encomenda> encomendas = List.of(
                new Encomenda("e1", "Pacote 1", "RC-1001", "emp-1", "c1", null, StatusEntrega.CONFIRMADA),
                new Encomenda("e2", "Pacote 2", "RC-1002", "emp-1", "c2", null, StatusEntrega.CONFIRMADA),
                new Encomenda("e3", "Pacote 3", "RC-1003", "emp-1", "c3", null, StatusEntrega.CONFIRMADA),
                new Encomenda("e4", "Pacote 4", "RC-1004", "emp-1", "c4", null, StatusEntrega.CONFIRMADA)
        );
        Map<String, Cliente> mapCli = Map.of("c1", c1, "c2", c2, "c3", c3, "c4", c4);

        RotaEntregador rotaEco = otimizador.otimizar(emp, motoEconomica, encomendas, mapCli, 6.00);
        RotaEntregador rotaCaro = otimizador.otimizar(emp, motoBeberrona, encomendas, mapCli, 6.00);
        RotaEntregador rotaBike = otimizador.otimizar(emp, bike, encomendas, mapCli, 6.00);

        // Mesmo tipo MOTO -> mesmo tempo estimado (velocidade fixa 35 km/h), porém custo distinto pelo km/L individual
        assertEquals(rotaEco.getTempoEstimadoMin(), rotaCaro.getTempoEstimadoMin(), 1e-6);
        assertTrue(rotaCaro.getCustoCombustivel() > rotaEco.getCustoCombustivel());
        assertEquals(0.0, rotaBike.getCustoCombustivel(), 1e-9);
        assertTrue(rotaBike.getEconomiaKm() > 0.0);
    }

    @Test
    void roteirizadorMultiEntregadorDeveFiltrarStatusEDevolverExcedentes() {
        GrafoConquista grafo = MapaConquistaData.getGrafo();
        RoteirizadorMultiEntregador cvrp = new RoteirizadorMultiEntregador(grafo);

        Empresa emp = new Empresa("emp-1", "Loja", "loja", "123", "",
                MapaConquistaData.buscarPorIdObrigatorio(1));

        Entregador disp1 = new Entregador("ent-1", "Moto 1", "m1", "1", TipoVeiculo.MOTO, 2, true, "#2563EB");
        Entregador indisp = new Entregador("ent-2", "Carro Off", "c1", "1", TipoVeiculo.CARRO, 10, false, "#7E22CE");
        Entregador disp2 = new Entregador("ent-3", "Moto 2", "m2", "1", TipoVeiculo.MOTO, 1, true, "#15803D");

        Cliente cli1 = new Cliente("cli-1", "A", "a", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(2));
        Cliente cli2 = new Cliente("cli-2", "B", "b", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(6));
        Cliente cli3 = new Cliente("cli-3", "C", "c", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(16));
        Cliente cli4 = new Cliente("cli-4", "D", "d", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(19));
        Cliente cli5 = new Cliente("cli-5", "E", "e", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(12));

        List<Encomenda> pedidos = List.of(
                new Encomenda("p1", "P1", "RC-1001", "emp-1", "cli-1", null, StatusEntrega.CONFIRMADA),
                new Encomenda("p2", "P2", "RC-1002", "emp-1", "cli-2", null, StatusEntrega.CONFIRMADA),
                new Encomenda("p3", "P3", "RC-1003", "emp-1", "cli-3", null, StatusEntrega.CONFIRMADA),
                new Encomenda("p4", "P4", "RC-1004", "emp-1", "cli-4", null, StatusEntrega.CONFIRMADA),
                new Encomenda("p5", "P5", "RC-1005", "emp-1", "cli-5", null, StatusEntrega.AGUARDANDO_CONFIRMACAO)
        );

        RoteirizadorMultiEntregador.ResultadoRoteirizacao res = cvrp.calcularRotas(
                emp,
                pedidos,
                List.of(disp1, indisp, disp2),
                Map.of("cli-1", cli1, "cli-2", cli2, "cli-3", cli3, "cli-4", cli4, "cli-5", cli5),
                5.89);

        assertEquals(4, res.getTotalConfirmadasConsideradas());
        int totalAlocadas = 0;
        for (RotaEntregador r : res.getRotas()) {
            totalAlocadas += r.getEncomendasOrdenadas().size();
            assertNotEquals(indisp, r.getEntregador());
        }
        assertEquals(3, totalAlocadas);
        assertEquals(1, res.getEncomendasExcedentes().size());
        assertEquals(StatusEntrega.CONFIRMADA, res.getEncomendasExcedentes().get(0).getStatus());
    }
}
