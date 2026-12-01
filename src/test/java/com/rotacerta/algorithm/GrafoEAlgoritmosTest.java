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

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class GrafoEAlgoritmosTest {

    @Test
    void grafoDeVitoriaDaConquistaDeveConterMalhaRealEnderecosECep() {
        GrafoConquista grafo = MapaConquistaData.getGrafo();
        assertTrue(grafo.getQuantidadePontos() > 5000, "Malha real deve conter milhares de nos");
        assertTrue(grafo.isConexo(), "Grafo viario completo deve ser 100% conexo");
        assertFalse(MapaConquistaData.getAreasMapa().isEmpty(), "Deve conter parques e Lagoa das Bateias");

        int qtdPontosSelecao = MapaConquistaData.getPontosOrdenados().size();
        assertTrue(qtdPontosSelecao >= 34 && qtdPontosSelecao <= 55,
                "Deve ter menos pontos na tela para nao poluir o mapa (atual: " + qtdPontosSelecao + ")");
        assertEquals(5, PaletaCoresRota.CORES.size(), "Deve oferecer exatamente 5 cores");

        for (PontoMapa p : grafo.getPontos()) {
            assertTrue(p.getLat() >= -14.905 && p.getLat() <= -14.815);
            assertTrue(p.getLon() >= -40.895 && p.getLon() <= -40.795);
        }

        String[] nomesObrigatorios = {
                "Centro (Praça Tancredo Neves)", "Av. Olívia Flores", "Boulevard Shopping",
                "UESB", "Candeias", "Recreio", "Av. Bartolomeu de Gusmão",
                "Av. Juracy Magalhães", "Shopping Conquista Sul", "Felícia", "Boa Vista",
                "Urbis VI", "Primavera", "Alto Maron", "Guarani", "Bairro Brasil",
                "Praça Mármore Neto", "Av. Brumado", "Patagônia", "Ibirapuera", "Kadija",
                "Jurema", "Lagoa das Bateias", "Av. Integração (BR-116)", "Zabelê",
                "Miro Cairo", "Campinhos", "Universidade", "Espírito Santo",
                "São Vicente", "Cruzeiro", "Pedrinhas"
        };

        ArrayList<String> nomesNoGrafo = new ArrayList<>();
        for (PontoMapa p : MapaConquistaData.getPontosPrincipais()) {
            nomesNoGrafo.add(p.getNome());
        }

        for (String obrigatorio : nomesObrigatorios) {
            assertTrue(nomesNoGrafo.contains(obrigatorio), "Ponto obrigatorio ausente: " + obrigatorio);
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
                res.getNos().get(0).getId(), res.getNos().get(1).getId());
        assertNotNull(primeiroTrecho);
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

        ArrayList<String> empLista = new ArrayList<>();
        empLista.add("emp-1");

        Entregador motoEconomica = new Entregador("ent-1", "Moto 45", "m45", "1",
                TipoVeiculo.MOTO, 45.0, 5, true, "#2563EB", "ENT-1111", empLista);
        Entregador motoBeberrona = new Entregador("ent-2", "Moto 25", "m25", "1",
                TipoVeiculo.MOTO, 25.0, 5, true, "#15803D", "ENT-2222", empLista);
        Entregador bike = new Entregador("ent-b", "Bike Eco", "bike", "123",
                TipoVeiculo.BICICLETA, 5, true, "#EA580C");

        Cliente c1 = new Cliente("c1", "Cli 1", "c1", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(4));
        Cliente c2 = new Cliente("c2", "Cli 2", "c2", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(26));
        Cliente c3 = new Cliente("c3", "Cli 3", "c3", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(5));
        Cliente c4 = new Cliente("c4", "Cli 4", "c4", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(25));

        ArrayList<Cliente> listaClientes = new ArrayList<>();
        listaClientes.add(c1);
        listaClientes.add(c2);
        listaClientes.add(c3);
        listaClientes.add(c4);

        ArrayList<Encomenda> encomendas = new ArrayList<>();
        encomendas.add(new Encomenda("e1", "Pacote 1", "RC-1001", "emp-1", "c1", null, StatusEntrega.CONFIRMADA));
        encomendas.add(new Encomenda("e2", "Pacote 2", "RC-1002", "emp-1", "c2", null, StatusEntrega.CONFIRMADA));
        encomendas.add(new Encomenda("e3", "Pacote 3", "RC-1003", "emp-1", "c3", null, StatusEntrega.CONFIRMADA));
        encomendas.add(new Encomenda("e4", "Pacote 4", "RC-1004", "emp-1", "c4", null, StatusEntrega.CONFIRMADA));

        RotaEntregador rotaEco = otimizador.otimizar(emp, motoEconomica, encomendas, listaClientes, 6.00);
        RotaEntregador rotaCaro = otimizador.otimizar(emp, motoBeberrona, encomendas, listaClientes, 6.00);
        RotaEntregador rotaBike = otimizador.otimizar(emp, bike, encomendas, listaClientes, 6.00);

        assertEquals(rotaEco.getTempoEstimadoMin(), rotaCaro.getTempoEstimadoMin(), 1e-6);
        assertTrue(rotaCaro.getCustoCombustivel() > rotaEco.getCustoCombustivel());
        assertEquals(0.0, rotaBike.getCustoCombustivel(), 1e-9);
        assertTrue(rotaBike.getEconomiaKm() > 0.0);
    }

    @Test
    void roteirizadorMultiEntregadorDeveFiltrarStatusEDevolverExcedentes() {
        GrafoConquista grafo = MapaConquistaData.getGrafo();
        RoteirizadorMultiEntregador roteirizador = new RoteirizadorMultiEntregador(grafo);

        Empresa emp = new Empresa("emp-1", "Loja", "loja", "123", "",
                MapaConquistaData.buscarPorIdObrigatorio(1));

        Entregador disp1 = new Entregador("ent-1", "Moto 1", "m1", "1", TipoVeiculo.MOTO, 2, true, "#2563EB");
        Entregador indisp = new Entregador("ent-2", "Carro Off", "c1", "1", TipoVeiculo.CARRO, 10, false, "#7E22CE");
        Entregador disp2 = new Entregador("ent-3", "Moto 2", "m2", "1", TipoVeiculo.MOTO, 1, true, "#15803D");

        ArrayList<Entregador> frota = new ArrayList<>();
        frota.add(disp1);
        frota.add(indisp);
        frota.add(disp2);

        ArrayList<Cliente> clientes = new ArrayList<>();
        clientes.add(new Cliente("cli-1", "A", "a", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(2)));
        clientes.add(new Cliente("cli-2", "B", "b", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(6)));
        clientes.add(new Cliente("cli-3", "C", "c", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(16)));
        clientes.add(new Cliente("cli-4", "D", "d", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(19)));
        clientes.add(new Cliente("cli-5", "E", "e", "1", "77", MapaConquistaData.buscarPorIdObrigatorio(12)));

        ArrayList<Encomenda> pedidos = new ArrayList<>();
        pedidos.add(new Encomenda("p1", "P1", "RC-1001", "emp-1", "cli-1", null, StatusEntrega.CONFIRMADA));
        pedidos.add(new Encomenda("p2", "P2", "RC-1002", "emp-1", "cli-2", null, StatusEntrega.CONFIRMADA));
        pedidos.add(new Encomenda("p3", "P3", "RC-1003", "emp-1", "cli-3", null, StatusEntrega.CONFIRMADA));
        pedidos.add(new Encomenda("p4", "P4", "RC-1004", "emp-1", "cli-4", null, StatusEntrega.CONFIRMADA));
        pedidos.add(new Encomenda("p5", "P5", "RC-1005", "emp-1", "cli-5", null, StatusEntrega.AGUARDANDO_CONFIRMACAO));

        RoteirizadorMultiEntregador.ResultadoRoteirizacao res = roteirizador.calcularRotas(
                emp, pedidos, frota, clientes, 5.89);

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
