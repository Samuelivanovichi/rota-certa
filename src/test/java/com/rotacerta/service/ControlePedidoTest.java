package com.rotacerta.service;

import com.rotacerta.exception.CodigoConfirmacaoInvalidoException;
import com.rotacerta.exception.PedidoInvalidoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.RepositorioPedido;
import com.rotacerta.model.RepositorioUsuario;
import com.rotacerta.model.StatusPedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControlePedidoTest {

    @TempDir
    Path pastaTemp;

    private ControleUsuario controleUsuario;
    private ControlePedido controlePedido;
    private Empresa empresa;
    private Cliente cliente;
    private Entregador entregador1;
    private Entregador entregador2;

    @BeforeEach
    void setUp() throws Exception {
        controleUsuario = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        controlePedido = new ControlePedido(new RepositorioPedido(pastaTemp));

        empresa = (Empresa) controleUsuario.cadastrarUsuario(PerfilUsuario.EMPRESA, "Papelaria", "123", "", "emp@r.com", "123", "Centro");
        cliente = (Cliente) controleUsuario.cadastrarUsuario(PerfilUsuario.USUARIO, "Camila", "456", "", "cli@r.com", "123", "Boa Vista");
        entregador1 = (Entregador) controleUsuario.cadastrarUsuario(PerfilUsuario.ENTREGADOR, "Lucas", "789", "", "ent1@r.com", "123", "Moto");
        entregador2 = (Entregador) controleUsuario.cadastrarUsuario(PerfilUsuario.ENTREGADOR, "Carla", "321", "", "ent2@r.com", "123", "Carro");
        entregador1.setLimiteEntregas(2);
    }

    @Test
    void deveBloquearCadastroQuandoEntregadorAtingirLimiteOuEstiverIndisponivel() {
        controlePedido.cadastrarPedido("Pedido 1", empresa.getId(), cliente.getId(), entregador1, "Rua A", LocalDate.now(), "08:00 - 12:00", empresa.getNome());
        controlePedido.cadastrarPedido("Pedido 2", empresa.getId(), cliente.getId(), entregador1, "Rua A", LocalDate.now(), "14:00 - 18:00", empresa.getNome());

        assertThrows(PedidoInvalidoException.class, () ->
                controlePedido.cadastrarPedido("Pedido 3", empresa.getId(), cliente.getId(), entregador1, "Rua A", LocalDate.now(), "18:00 - 20:00", empresa.getNome()));

        controleUsuario.alternarDisponibilidadeEntregador(entregador2.getId());
        assertThrows(PedidoInvalidoException.class, () ->
                controlePedido.cadastrarPedido("Pedido 4", empresa.getId(), cliente.getId(), entregador2, "Rua A", LocalDate.now(), "18:00 - 20:00", empresa.getNome()));
    }

    @Test
    void deveValidarIdentidadeDoEntregadorEBloquearReatribuicaoAposAceite() {
        Pedido pedido = controlePedido.cadastrarPedido("Pedido 1", empresa.getId(), cliente.getId(), entregador1, "Rua A", LocalDate.now(), "08:00 - 12:00", empresa.getNome());

        assertThrows(PedidoInvalidoException.class, () ->
                controlePedido.aceitarEntrega(pedido.getId(), entregador2.getId(), entregador2.getNome()));

        controlePedido.aceitarEntrega(pedido.getId(), entregador1.getId(), entregador1.getNome());
        assertThrows(PedidoInvalidoException.class, () -> controlePedido.reatribuirEntregador(pedido.getId(), entregador2));

        controlePedido.liberarEntrega(pedido.getId(), entregador1.getId(), entregador1.getNome());
        controlePedido.reatribuirEntregador(pedido.getId(), entregador2);
        assertEquals(entregador2.getId(), pedido.getEntregadorId());
    }

    @Test
    void deveValidarEntregaComCodigoCompletoOuApenasDigitosEBloquearAlteracoesPosteriores() throws Exception {
        Pedido pedido = controlePedido.cadastrarPedido("Notebook", empresa.getId(), cliente.getId(), entregador1, "Rua A", LocalDate.now(), "08:00 - 12:00", empresa.getNome());
        controlePedido.enviarParaTentativa(pedido.getId());

        assertThrows(CodigoConfirmacaoInvalidoException.class, () ->
                controlePedido.validarEntrega(pedido.getId(), "0000", "Camila", entregador1.getId(), entregador1.getNome()));

        String codigoComPrefixoMinusculo = "  " + pedido.getCodigoConfirmacao().toLowerCase() + "  ";
        controlePedido.validarEntrega(pedido.getId(), codigoComPrefixoMinusculo, "", entregador1.getId(), entregador1.getNome());

        assertEquals(StatusPedido.ENTREGUE, pedido.getStatus());
        assertEquals("Destinatário", pedido.getRecebidoPor());
        assertThrows(PedidoInvalidoException.class, () -> controlePedido.enviarParaTentativa(pedido.getId()));
        assertThrows(PedidoInvalidoException.class, () -> controlePedido.registrarFalha(pedido.getId(), "Ausente", "", entregador1.getId(), entregador1.getNome()));
    }

    @Test
    void deveRespeitarFluxoDeIndisponibilidadeEReagendamento() {
        Pedido pSemData = controlePedido.cadastrarPedido("Item 1", empresa.getId(), cliente.getId(), entregador1, "Rua A", LocalDate.now(), "08:00 - 12:00", empresa.getNome());
        Pedido pComData = controlePedido.cadastrarPedido("Item 2", empresa.getId(), cliente.getId(), entregador1, "Rua A", LocalDate.now(), "14:00 - 18:00", empresa.getNome());

        controlePedido.registrarIndisponivel(pSemData.getId(), "Viagem", null, null);
        assertEquals(StatusPedido.INDISPONIVEL, pSemData.getStatus());
        assertThrows(PedidoInvalidoException.class, () -> controlePedido.enviarParaTentativa(pSemData.getId()));

        LocalDate amanha = LocalDate.now().plusDays(1);
        controlePedido.registrarIndisponivel(pComData.getId(), "No trabalho", amanha, "18:00 - 20:00");
        assertEquals(StatusPedido.REAGENDAMENTO_SOLICITADO, pComData.getStatus());

        controlePedido.aprovarReagendamento(pComData.getId(), null, null);
        assertEquals(StatusPedido.REAGENDADO, pComData.getStatus());
        assertEquals(amanha, pComData.getDataPrevista());
        assertTrue(pComData.isFoiReagendado());
    }

    @Test
    void deveOrdenarPedidosDoEntregadorPorDataPrevista() {
        LocalDate hoje = LocalDate.now();
        Pedido pFuturo = controlePedido.cadastrarPedido("Futuro", empresa.getId(), cliente.getId(), entregador1, "Rua A", hoje.plusDays(2), "08:00 - 12:00", empresa.getNome());
        Pedido pHoje = controlePedido.cadastrarPedido("Hoje", empresa.getId(), cliente.getId(), entregador1, "Rua A", hoje, "08:00 - 12:00", empresa.getNome());

        List<Pedido> lista = controlePedido.listarPorEntregador(entregador1.getId());
        assertEquals(pHoje.getId(), lista.get(0).getId());
        assertEquals(pFuturo.getId(), lista.get(1).getId());
    }
}