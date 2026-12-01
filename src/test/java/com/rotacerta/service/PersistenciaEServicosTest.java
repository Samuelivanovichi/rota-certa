package com.rotacerta.service;

import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.EntregaNaoConfirmadaException;
import com.rotacerta.exception.EntregadorIndisponivelException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TurnoEntrega;
import com.rotacerta.service.EncomendaService.OfertaLoja;
import com.rotacerta.service.EncomendaService.ResumoEconomia;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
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
    void fluxoCompletoDeConfirmacaoReagendamentoExcecoesEPersistencia(@TempDir Path tempDir) throws Exception {
        PersistenciaCsvService csv = new PersistenciaCsvService(tempDir);
        UsuarioService usuarioService = new UsuarioService(csv);
        EncomendaService encomendaService = new EncomendaService(csv);

        usuarioService.carregarCenarioDemo(encomendaService);

        assertTrue(Files.exists(tempDir.resolve("empresas.csv")));
        assertTrue(Files.exists(tempDir.resolve("clientes.csv")));
        assertTrue(Files.exists(tempDir.resolve("entregadores.csv")));
        assertTrue(Files.exists(tempDir.resolve("encomendas.csv")));

        // Confere empresas, entregadores e clientes do cenario
        Empresa vitoria = usuarioService.buscarEmpresaPorId("emp-1");
        Empresa kalunga = usuarioService.buscarEmpresaPorId("emp-2");
        assertNotNull(vitoria);
        assertNotNull(kalunga);
        assertEquals(5, usuarioService.listarEntregadores().size());
        assertEquals(12, usuarioService.listarClientes().size());
        assertEquals(4, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(6, usuarioService.listarClientesDaEmpresa("emp-2").size());

        // Excecoes de login e cadastro duplicado
        assertThrows(UsuarioNaoEncontradoException.class, () -> usuarioService.autenticar("inexistente", "123"));
        assertThrows(SenhaIncorretaException.class, () -> usuarioService.autenticar("vitoria", "errada"));
        assertThrows(CadastroDuplicadoException.class, () -> usuarioService.vincularClientePorCodigo("emp-2", "CL-1001"));

        // Vincula cliente sem vinculo (CL-1009) somente na Papelaria Vitoria
        usuarioService.vincularClientePorCodigo("emp-1", "CL-1009");
        assertEquals(5, usuarioService.listarClientesDaEmpresa("emp-1").size());
        assertEquals(6, usuarioService.listarClientesDaEmpresa("emp-2").size());

        // Trava principal do tema: tentar despachar encomenda AGUARDANDO_CONFIRMACAO deve lancar excecao
        Encomenda pendente = encomendaService.buscarPorId("enc-2");
        assertEquals(StatusEntrega.AGUARDANDO_CONFIRMACAO, pendente.getStatus());
        Entregador lucas = usuarioService.buscarEntregadorPorId("ent-1");

        ArrayList<Encomenda> lotePendente = new ArrayList<>();
        lotePendente.add(pendente);
        assertThrows(EntregaNaoConfirmadaException.class,
                () -> encomendaService.despacharParaEntregador(lotePendente, lucas));
        assertThrows(EntregaNaoConfirmadaException.class,
                () -> encomendaService.publicarNoRotaCerta(lotePendente));

        // Cliente avisa ausencia e reagenda -> contabiliza +1 viagem evitada
        encomendaService.reagendarPeloCliente("enc-2", LocalDate.now().plusDays(1), TurnoEntrega.NOITE, "Chego só à noite");
        assertEquals(StatusEntrega.REAGENDADA, pendente.getStatus());
        assertEquals(1, pendente.getViagensEvitadas());

        // Empresa aprova o reagendamento -> vira CONFIRMADA e pode ser despachada
        encomendaService.aprovarReagendamento("enc-2");
        assertEquals(StatusEntrega.CONFIRMADA, pendente.getStatus());
        assertEquals(1, encomendaService.despacharParaEntregador(lotePendente, lucas));
        assertEquals(StatusEntrega.EM_ROTA, pendente.getStatus());

        // Entregador conclui com codigo correto e falha com codigo errado
        assertFalse(encomendaService.validarEConcluirEntrega("enc-2", "RC-0000", lucas.getNome()));
        assertTrue(encomendaService.validarEConcluirEntrega("enc-2", "RC-1002", lucas.getNome()));
        assertEquals(StatusEntrega.ENTREGUE, pendente.getStatus());

        // Publica encomenda confirmada da Vitoria (enc-1) no Rota Certa para autonomo aceitar
        Encomenda enc1 = encomendaService.buscarPorId("enc-1");
        ArrayList<Encomenda> lotePub = new ArrayList<>();
        lotePub.add(enc1);
        assertEquals(1, encomendaService.publicarNoRotaCerta(lotePub));

        Entregador rafael = usuarioService.buscarEntregadorPorId("ent-5");
        ArrayList<OfertaLoja> ofertasRafael = encomendaService.listarEntregasPublicadasParaEntregador(rafael);
        ArrayList<OfertaLoja> ofertasLucas = encomendaService.listarEntregasPublicadasParaEntregador(lucas);
        assertEquals(1, acharOferta(ofertasRafael, "emp-1").getEncomendas().size());
        assertNull(acharOferta(ofertasLucas, "emp-1"));

        // Entregador indisponivel nao pode aceitar
        usuarioService.atualizarDisponibilidadeEntregador("ent-5", false);
        assertThrows(EntregadorIndisponivelException.class,
                () -> encomendaService.aceitarEntregaPublicada("emp-1", rafael, lotePub));

        usuarioService.atualizarDisponibilidadeEntregador("ent-5", true);
        assertEquals(1, encomendaService.aceitarEntregaPublicada("emp-1", rafael, lotePub));

        // Registra tentativa frustrada em enc-1
        encomendaService.registrarTentativaFrustrada("enc-1", rafael.getNome(), "Portão fechado");
        assertEquals(StatusEntrega.TENTATIVA_FRUSTRADA, enc1.getStatus());
        assertEquals(1, enc1.getTentativasFrustradas());

        // Confere resumo de economia da Papelaria Vitoria (enc-2 e enc-3 tiveram viagens evitadas)
        ResumoEconomia resumo = encomendaService.calcularResumoEmpresa("emp-1", 8.50, usuarioService.listarClientes());
        assertEquals(2, resumo.viagensEvitadas);
        assertEquals(17.00, resumo.economiaEstimadaReais, 0.01);
        assertTrue(resumo.kmEvitados > 0);

        // Recarrega do CSV e confirma que historico e contadores foram preservados
        UsuarioService uReload = new UsuarioService(csv);
        EncomendaService eReload = new EncomendaService(csv);
        uReload.carregarDoDisco();
        eReload.carregarDoDisco();

        Encomenda enc2Reload = eReload.buscarPorId("enc-2");
        assertNotNull(enc2Reload);
        assertEquals(StatusEntrega.ENTREGUE, enc2Reload.getStatus());
        assertEquals(1, enc2Reload.getViagensEvitadas());
        assertTrue(enc2Reload.getHistorico().size() >= 4);
    }
}
