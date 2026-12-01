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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Testes do fluxo completo de gerenciamento e confirmacao de entregas
public class SistemaEntregasTest {

    @TempDir
    Path pastaTemp;

    @Test
    void deveAutenticarRecuperarSenhaEBloquearEmailDuplicado() throws Exception {
        ControleUsuario controleUsuario = new ControleUsuario(new RepositorioUsuario(pastaTemp));

        Usuario cli = controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Ana Paula", "111.222.333-44",
                "(77) 99101-1111", "ana@email.com", "123", "Av. Olivia Flores, 1240");
        assertEquals(PerfilUsuario.USUARIO, cli.getPerfil());

        // e-mail repetido deve lancar excecao
        assertThrows(CadastroDuplicadoException.class, () -> controleUsuario.cadastrarUsuario(
                PerfilUsuario.EMPRESA, "Outra Conta", "12.345.678/0001-10",
                "(77) 3424-1100", "ana@email.com", "999", "Centro"));

        // senha errada e e-mail inexistente
        assertThrows(SenhaIncorretaException.class, () -> controleUsuario.login("ana@email.com", "errada"));
        assertThrows(UsuarioNaoEncontradoException.class, () -> controleUsuario.login("naoexiste@email.com", "123"));

        // recuperacao de senha
        controleUsuario.recuperarSenha("ana@email.com", "111.222.333-44", "novaSenha");
        Usuario logado = controleUsuario.login("ana@email.com", "novaSenha");
        assertEquals(cli.getId(), logado.getId());
    }

    @Test
    void deveExecutarCrudDePessoasAutorizadasEPersistirEmCsv() throws Exception {
        ControleUsuario controleUsuario = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        Usuario cli = controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Bruno Ferreira", "555.666.777-88",
                "(77) 99102-2222", "bruno@email.com", "123", "Rua Siqueira Campos, 410");

        PessoaAutorizada pa = controleUsuario.adicionarPessoaAutorizada(
                cli.getId(), "Luciana Ferreira", "Irma", "666.222.333-44", "(77) 99102-8888");
        controleUsuario.editarPessoaAutorizada(
                cli.getId(), pa.getId(), "Luciana F. Santos", "Irma", "666.222.333-44", "(77) 99999-0000");

        // recarrega do CSV para confirmar persistencia
        ControleUsuario recarregado = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        Cliente cliSalvo = recarregado.buscarClientePorId(cli.getId());
        assertNotNull(cliSalvo);
        assertEquals(1, cliSalvo.getPessoasAutorizadas().size());
        assertEquals("Luciana F. Santos", cliSalvo.getPessoasAutorizadas().get(0).getNome());

        recarregado.removerPessoaAutorizada(cli.getId(), pa.getId());
        assertEquals(0, recarregado.buscarClientePorId(cli.getId()).getPessoasAutorizadas().size());
    }

    @Test
    void deveExecutarFluxoCentralDisponibilidadeReagendamentoValidacaoEIndicadores() throws Exception {
        ControleUsuario controleUsuario = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        ControlePedido controlePedido = new ControlePedido(new RepositorioPedido(pastaTemp));

        Empresa emp = (Empresa) controleUsuario.cadastrarUsuario(
                PerfilUsuario.EMPRESA, "Papelaria Vitoria", "12.345.678/0001-10",
                "(77) 3424-1100", "vitoria@rotacerta.com", "123", "Centro");
        Cliente cli = (Cliente) controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Camila Rocha", "666.777.888-99",
                "(77) 99103-3333", "camila@email.com", "123", "Boa Vista");
        Entregador ent = (Entregador) controleUsuario.cadastrarUsuario(
                PerfilUsuario.ENTREGADOR, "Lucas Oliveira", "111.222.333-44",
                "(77) 98811-1001", "lucas@rotacerta.com", "123", "Moto CG 160");

        // 1. Empresa cadastra pedido -> inicia em AGUARDANDO_CONFIRMACAO com codigo RC-XXXX
        Pedido p1 = controlePedido.cadastrarPedido(
                "Kit Escolar", emp.getId(), cli.getId(), ent.getId(),
                cli.getEndereco(), LocalDate.now(), "14:00 - 18:00", emp.getNome());
        assertEquals(StatusPedido.AGUARDANDO_CONFIRMACAO, p1.getStatus());
        assertTrue(p1.getCodigoConfirmacao().startsWith("RC-"));

        // 2. Cliente testa Pendente -> Disponivel -> Empresa envia para tentativa
        controlePedido.marcarIndefinido(p1.getId());
        assertEquals(StatusPedido.PENDENTE, p1.getStatus());
        controlePedido.marcarDisponivel(p1.getId());
        assertEquals(StatusPedido.CONFIRMADO, p1.getStatus());
        controlePedido.enviarParaTentativa(p1.getId());
        assertEquals(StatusPedido.EM_ROTA, p1.getStatus());

        // 3. Validacao do codigo: codigo errado bloqueia; codigo certo conclui entrega
        assertThrows(CodigoConfirmacaoInvalidoException.class, () ->
                controlePedido.validarEConcluirEntrega(p1.getId(), "RC-0000", "Camila Rocha", ent.getNome()));
        assertEquals(StatusPedido.EM_ROTA, p1.getStatus());

        controlePedido.validarEConcluirEntrega(p1.getId(), p1.getCodigoConfirmacao(), "Camila Rocha", ent.getNome());
        assertEquals(StatusPedido.ENTREGUE, p1.getStatus());
        assertEquals("Camila Rocha", p1.getRecebidoPor());

        // 4. Fluxo de reagendamento + tentativa malsucedida em segundo pedido
        Pedido p2 = controlePedido.cadastrarPedido(
                "Impressora Wi-Fi", emp.getId(), cli.getId(), ent.getId(),
                cli.getEndereco(), LocalDate.now(), "08:00 - 12:00", emp.getNome());
        controlePedido.marcarIndisponivel(p2.getId(), "Fora de casa");
        assertEquals(StatusPedido.INDISPONIVEL, p2.getStatus());

        controlePedido.solicitarReagendamento(p2.getId(), LocalDate.now().plusDays(1), "18:00 - 20:00", "So a noite");
        assertEquals(StatusPedido.REAGENDAMENTO_SOLICITADO, p2.getStatus());

        controlePedido.aprovarReagendamento(p2.getId(), LocalDate.now().plusDays(1), "18:00 - 20:00");
        assertEquals(StatusPedido.REAGENDADO, p2.getStatus());
        assertTrue(p2.isFoiReagendado());

        controlePedido.registrarTentativaMalsucedida(p2.getId(), "Destinatário ausente", "Portao fechado", ent.getNome());
        assertEquals(StatusPedido.NAO_REALIZADO, p2.getStatus());
        assertEquals(1, p2.getTotalTentativasMalsucedidas());

        // 5. Dashboard de indicadores da empresa
        ControlePedido.ResumoIndicadores resumo = controlePedido.calcularIndicadores(
                emp.getId(), "Todos os períodos", controleUsuario.listarEntregadores());
        assertEquals(2, resumo.getTotalCadastrados());
        assertEquals(1, resumo.getConcluidas());
        assertEquals(1, resumo.getNaoRealizadas());
        assertEquals(1, resumo.getReagendados());
        assertEquals(50.0, resumo.getPercentualSucesso(), 0.01);
        assertEquals(1, resumo.getMotivosFrequentes().size());
        assertEquals("Destinatário ausente", resumo.getMotivosFrequentes().get(0).getMotivo());
        assertEquals(1, resumo.getDesempenhoEntregadores().size());

        // 6. Persistencia CSV dos pedidos
        ControlePedido recarregado = new ControlePedido(new RepositorioPedido(pastaTemp));
        assertEquals(2, recarregado.listarTodos().size());
        assertFalse(recarregado.buscarPorId(p1.getId()).getHistorico().isEmpty());
    }
}
