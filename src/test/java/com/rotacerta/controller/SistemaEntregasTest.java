package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.RepositorioPedido;
import com.rotacerta.model.RepositorioUsuario;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.model.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SistemaEntregasTest {

    @TempDir
    Path pastaTemp;

    @Test
    void deveTestarLoginRecuperacaoCadastroEPessoasAutorizadas() throws Exception {
        ControleUsuario controleUsuario = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        Usuario cliente = controleUsuario.cadastrarUsuario(PerfilUsuario.USUARIO, "Ana Paula", "111.222.333-44",
                "(77) 99101-1111", "ana@email.com", "123", "Candeias");

        assertThrows(CadastroDuplicadoException.class, () -> controleUsuario.cadastrarUsuario(
                PerfilUsuario.EMPRESA, "Duplicada", "", "", "ana@email.com", "123", "Centro"));
        assertThrows(SenhaIncorretaException.class, () -> controleUsuario.login("ana@email.com", "errada"));
        assertThrows(UsuarioNaoEncontradoException.class, () -> controleUsuario.login("x@x.com", "123"));

        controleUsuario.recuperarSenha("ana@email.com", "111.222.333-44", "456");
        assertEquals(cliente.getId(), controleUsuario.login("ana@email.com", "456").getId());

        PessoaAutorizada pessoa = controleUsuario.adicionarPessoaAutorizada(cliente.getId(), "Marcos", "Conjuge", "555", "999");
        controleUsuario.editarPessoaAutorizada(cliente.getId(), pessoa.getId(), "Marcos Souza", "Conjuge", "555", "999");

        ControleUsuario recarregado = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        Cliente clienteSalvo = recarregado.buscarClientePorId(cliente.getId());
        assertEquals(1, clienteSalvo.getPessoasAutorizadas().size());
        assertEquals("Marcos Souza", clienteSalvo.getPessoasAutorizadas().get(0).getNome());
    }

    @Test
    void deveTestarLimiteEntregadorAceiteBloqueioEntregueEIndicadores() throws Exception {
        ControleUsuario controleUsuario = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        ControlePedido controlePedido = new ControlePedido(new RepositorioPedido(pastaTemp));

        Empresa empresa = (Empresa) controleUsuario.cadastrarUsuario(PerfilUsuario.EMPRESA, "Papelaria Vitoria", "123", "", "v@r.com", "123", "Centro");
        Cliente cliente = (Cliente) controleUsuario.cadastrarUsuario(PerfilUsuario.USUARIO, "Camila", "456", "", "c@r.com", "123", "Boa Vista");
        Entregador entregador1 = (Entregador) controleUsuario.cadastrarUsuario(PerfilUsuario.ENTREGADOR, "Lucas", "789", "", "l@r.com", "123", "Moto");
        Entregador entregador2 = (Entregador) controleUsuario.cadastrarUsuario(PerfilUsuario.ENTREGADOR, "Carla", "321", "", "ca@r.com", "123", "Carro");
        entregador1.setLimiteEntregas(2);

        Pedido pedido1 = controlePedido.cadastrarPedido("Kit Escolar", empresa.getId(), cliente.getId(), entregador1,
                cliente.getEndereco(), LocalDate.now(), "14:00 - 18:00", empresa.getNome());
        Pedido pedido2 = controlePedido.cadastrarPedido("Impressora", empresa.getId(), cliente.getId(), entregador1,
                cliente.getEndereco(), LocalDate.now(), "08:00 - 12:00", empresa.getNome());

        assertThrows(PedidoInvalidoException.class, () -> controlePedido.cadastrarPedido(
                "Caderno Extra", empresa.getId(), cliente.getId(), entregador1, cliente.getEndereco(), LocalDate.now(), "14:00 - 18:00", empresa.getNome()));

        controlePedido.aceitarEntrega(pedido1.getId(), entregador1.getNome());
        assertThrows(PedidoInvalidoException.class, () -> controlePedido.reatribuirEntregador(pedido1.getId(), entregador2));

        controlePedido.liberarEntrega(pedido1.getId(), entregador1.getNome());
        controlePedido.reatribuirEntregador(pedido1.getId(), entregador2);
        assertEquals(entregador2.getId(), pedido1.getEntregadorId());

        controlePedido.marcarDisponivel(pedido1.getId());
        assertEquals(StatusPedido.CONFIRMADO, pedido1.getStatus());
        controlePedido.enviarParaTentativa(pedido1.getId());
        assertThrows(CodigoConfirmacaoInvalidoException.class, () ->
                controlePedido.validarEntrega(pedido1.getId(), "0000", "Camila", entregador2.getNome()));

        String quatroDigitos = pedido1.getCodigoConfirmacao().replace("RC-", "");
        controlePedido.validarEntrega(pedido1.getId(), quatroDigitos, "Camila", entregador2.getNome());
        assertEquals(StatusPedido.ENTREGUE, pedido1.getStatus());

        assertThrows(PedidoInvalidoException.class, () -> controlePedido.enviarParaTentativa(pedido1.getId()));
        assertThrows(PedidoInvalidoException.class, () -> controlePedido.aprovarReagendamento(pedido1.getId(), LocalDate.now().plusDays(1), "14:00 - 18:00"));
        assertThrows(PedidoInvalidoException.class, () -> controlePedido.reatribuirEntregador(pedido1.getId(), entregador1));

        controlePedido.registrarIndisponivel(pedido2.getId(), "Estarei no trabalho ou aula", LocalDate.now().plusDays(1), "18:00 - 20:00");
        assertEquals(StatusPedido.REAGENDAMENTO_SOLICITADO, pedido2.getStatus());
        controlePedido.aprovarReagendamento(pedido2.getId(), LocalDate.now().plusDays(1), "18:00 - 20:00");
        assertEquals(StatusPedido.REAGENDADO, pedido2.getStatus());
        assertTrue(pedido2.isFoiReagendado());

        controlePedido.registrarFalha(pedido2.getId(), "Destinatário ausente", "", entregador1.getNome());
        assertEquals(StatusPedido.NAO_REALIZADO, pedido2.getStatus());

        IndicadoresResumo indicadores = IndicadoresResumo.calcular(
                controlePedido.listarPorEmpresa(empresa.getId()), "Todos os períodos", controleUsuario.listarEntregadores());
        assertEquals(2, indicadores.totalCadastrados);
        assertEquals(1, indicadores.concluidas);
        assertEquals(1, indicadores.naoRealizadas);
        assertEquals(50.0, indicadores.percentualSucesso, 0.01);
    }
}
