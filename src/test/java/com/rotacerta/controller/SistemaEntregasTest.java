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

// Testes principais do sistema de gerenciamento e confirmacao de entregas
public class SistemaEntregasTest {

    @TempDir
    Path pastaTemp;

    @Test
    void deveTestarLoginRecuperacaoCadastroEPessoasAutorizadas() throws Exception {
        ControleUsuario ctrlU = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        Usuario cli = ctrlU.cadastrarUsuario(PerfilUsuario.USUARIO, "Ana Paula", "111.222.333-44",
                "(77) 99101-1111", "ana@email.com", "123", "Candeias");

        assertThrows(CadastroDuplicadoException.class, () -> ctrlU.cadastrarUsuario(
                PerfilUsuario.EMPRESA, "Duplicada", "", "", "ana@email.com", "123", "Centro"));
        assertThrows(SenhaIncorretaException.class, () -> ctrlU.login("ana@email.com", "errada"));
        assertThrows(UsuarioNaoEncontradoException.class, () -> ctrlU.login("x@x.com", "123"));

        ctrlU.recuperarSenha("ana@email.com", "111.222.333-44", "456");
        assertEquals(cli.getId(), ctrlU.login("ana@email.com", "456").getId());

        PessoaAutorizada pa = ctrlU.adicionarPessoaAutorizada(cli.getId(), "Marcos", "Conjuge", "555", "999");
        ctrlU.editarPessoaAutorizada(cli.getId(), pa.getId(), "Marcos Souza", "Conjuge", "555", "999");

        // recarrega do .ser para confirmar persistencia
        ControleUsuario recarregado = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        Cliente salvo = recarregado.buscarClientePorId(cli.getId());
        assertEquals(1, salvo.getPessoasAutorizadas().size());
        assertEquals("Marcos Souza", salvo.getPessoasAutorizadas().get(0).getNome());
    }

    @Test
    void deveTestarFluxoCompletoDeEntregaReagendamentoCodigoEIndicadores() throws Exception {
        ControleUsuario ctrlU = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        ControlePedido ctrlP = new ControlePedido(new RepositorioPedido(pastaTemp));

        Empresa emp = (Empresa) ctrlU.cadastrarUsuario(PerfilUsuario.EMPRESA, "Papelaria Vitoria", "123", "", "v@r.com", "123", "Centro");
        Cliente cli = (Cliente) ctrlU.cadastrarUsuario(PerfilUsuario.USUARIO, "Camila", "456", "", "c@r.com", "123", "Boa Vista");
        Entregador ent = (Entregador) ctrlU.cadastrarUsuario(PerfilUsuario.ENTREGADOR, "Lucas", "789", "", "l@r.com", "123", "Moto");

        Pedido p1 = ctrlP.cadastrarPedido("Kit Escolar", emp.getId(), cli.getId(), ent.getId(),
                cli.getEndereco(), LocalDate.now(), "14:00 - 18:00", emp.getNome());
        assertEquals(StatusPedido.AGUARDANDO_CONFIRMACAO, p1.getStatus());

        ctrlP.marcarIndefinido(p1.getId());
        assertEquals(StatusPedido.PENDENTE, p1.getStatus());
        ctrlP.marcarDisponivel(p1.getId());
        assertEquals(StatusPedido.CONFIRMADO, p1.getStatus());
        ctrlP.enviarParaTentativa(p1.getId());
        assertEquals(StatusPedido.EM_ROTA, p1.getStatus());

        assertThrows(CodigoConfirmacaoInvalidoException.class, () ->
                ctrlP.validarEConcluirEntrega(p1.getId(), "RC-0000", "Camila", ent.getNome()));

        ctrlP.validarEConcluirEntrega(p1.getId(), p1.getCodigoConfirmacao(), "Camila", ent.getNome());
        assertEquals(StatusPedido.ENTREGUE, p1.getStatus());

        Pedido p2 = ctrlP.cadastrarPedido("Impressora", emp.getId(), cli.getId(), ent.getId(),
                cli.getEndereco(), LocalDate.now(), "08:00 - 12:00", emp.getNome());
        ctrlP.solicitarReagendamento(p2.getId(), LocalDate.now().plusDays(1), "18:00 - 20:00", "Aula");
        assertEquals(StatusPedido.REAGENDAMENTO_SOLICITADO, p2.getStatus());
        ctrlP.aprovarReagendamento(p2.getId(), LocalDate.now().plusDays(1), "18:00 - 20:00");
        assertEquals(StatusPedido.REAGENDADO, p2.getStatus());
        assertTrue(p2.isFoiReagendado());

        ctrlP.registrarTentativaMalsucedida(p2.getId(), "Destinatário ausente", "", ent.getNome());
        assertEquals(StatusPedido.NAO_REALIZADO, p2.getStatus());

        IndicadoresResumo ind = IndicadoresResumo.calcular(
                ctrlP.listarPorEmpresa(emp.getId()), "Todos os períodos", ctrlU.listarEntregadores());
        assertEquals(2, ind.totalCadastrados);
        assertEquals(1, ind.concluidas);
        assertEquals(1, ind.naoRealizadas);
        assertEquals(1, ind.reagendados);
        assertEquals(50.0, ind.percentualSucesso, 0.01);

        ControlePedido recarregado = new ControlePedido(new RepositorioPedido(pastaTemp));
        assertEquals(2, recarregado.listarTodos().size());
    }
}
