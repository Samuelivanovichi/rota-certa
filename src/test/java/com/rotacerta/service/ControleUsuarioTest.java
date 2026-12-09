package com.rotacerta.service;

import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.RepositorioUsuario;
import com.rotacerta.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ControleUsuarioTest {

    @TempDir
    Path pastaTemp;

    private ControleUsuario controleUsuario;

    @BeforeEach
    void setUp() {
        controleUsuario = new ControleUsuario(new RepositorioUsuario(pastaTemp));
    }

    @Test
    void deveCadastrarELogarNormalizandoEmail() throws Exception {
        Usuario cadastrado = controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Ana Paula", "111.222.333-44",
                "(77) 99101-1111", "  ANA@Email.com  ", "123", "Candeias");

        assertEquals("CLI-1", cadastrado.getId());
        Usuario logado = controleUsuario.login("ana@email.com", "123");
        assertEquals(cadastrado.getId(), logado.getId());
    }

    @Test
    void deveLancarExcecoesDeAutenticacaoECadastroInvalido() throws Exception {
        controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Ana", "111", "77", "ana@email.com", "123", "Rua A");

        assertThrows(CadastroDuplicadoException.class, () ->
                controleUsuario.cadastrarUsuario(PerfilUsuario.EMPRESA, "Loja", "222", "77", "ANA@email.com", "123", "Rua B"));

        assertThrows(IllegalArgumentException.class, () ->
                controleUsuario.cadastrarUsuario(PerfilUsuario.USUARIO, "Sem Arroba", "111", "77", "emailinvalido", "123", "Rua A"));

        assertThrows(SenhaIncorretaException.class, () ->
                controleUsuario.login("ana@email.com", "senhaErrada"));

        assertThrows(UsuarioNaoEncontradoException.class, () ->
                controleUsuario.login("naoexiste@email.com", "123"));
    }

    @Test
    void deveBloquearRecuperacaoDeSenhaSemDocumentoOuComDocumentoDivergente() throws Exception {
        controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Ana", "111.222.333-44", "77", "ana@email.com", "123", "Rua A");
        controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "SemDoc", "", "77", "semdoc@email.com", "123", "Rua B");

        assertThrows(IllegalArgumentException.class, () ->
                controleUsuario.recuperarSenha("semdoc@email.com", "", "novaSenha"));

        assertThrows(IllegalArgumentException.class, () ->
                controleUsuario.recuperarSenha("ana@email.com", "999.999.999-99", "novaSenha"));

        controleUsuario.recuperarSenha("ana@email.com", "11122233344", "novaSenha");
        assertNotNull(controleUsuario.login("ana@email.com", "novaSenha"));
    }

    @Test
    void deveGerenciarCrudDePessoasAutorizadasEPersistir() throws Exception {
        Usuario cliente = controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Ana", "111", "77", "ana@email.com", "123", "Rua A");

        PessoaAutorizada p1 = controleUsuario.adicionarPessoaAutorizada(cliente.getId(), "Marcos", "Cônjuge", "555", "999");
        PessoaAutorizada p2 = controleUsuario.adicionarPessoaAutorizada(cliente.getId(), "José", "Porteiro", "666", "888");

        controleUsuario.editarPessoaAutorizada(cliente.getId(), p1.getId(), "Marcos Souza", "Esposo", "555", "999");
        controleUsuario.removerPessoaAutorizada(cliente.getId(), p2.getId());

        ControleUsuario recarregado = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        Cliente clienteSalvo = recarregado.buscarClientePorId(cliente.getId());

        assertEquals(1, clienteSalvo.getPessoasAutorizadas().size());
        assertEquals("Marcos Souza", clienteSalvo.getPessoasAutorizadas().get(0).getNome());
        assertEquals("Esposo", clienteSalvo.getPessoasAutorizadas().get(0).getParentesco());
    }

    @Test
    void deveValidarSettersDeUsuarioEPessoaAutorizada() throws Exception {
        Usuario usuario = controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Ana", "111", "77", "ana@email.com", "123", "Rua A");

        assertThrows(IllegalArgumentException.class, () -> usuario.setNome("   "));
        assertThrows(IllegalArgumentException.class, () -> usuario.setSenha(""));

        PessoaAutorizada pessoa = new PessoaAutorizada("AUT-1", "Carlos", "Amigo", "123", "77");
        assertThrows(IllegalArgumentException.class, () -> pessoa.setNome(null));
    }

    @Test
    void deveAlternarDisponibilidadeDoEntregador() throws Exception {
        Entregador entregador = (Entregador) controleUsuario.cadastrarUsuario(
                PerfilUsuario.ENTREGADOR, "Lucas", "789", "77", "lucas@r.com", "123", "Moto");

        assertTrue(entregador.isDisponivel());
        controleUsuario.alternarDisponibilidadeEntregador(entregador.getId());
        assertFalse(controleUsuario.buscarEntregadorPorId(entregador.getId()).isDisponivel());
    }

    @Test
    void deveIsolarCadastrosPorEmpresaEVincularPorCodigo() throws Exception {
        Empresa emp1 = (Empresa) controleUsuario.cadastrarUsuario(
                PerfilUsuario.EMPRESA, "Loja Um", "111", "77", "emp1@r.com", "123", "Centro");
        Empresa emp2 = (Empresa) controleUsuario.cadastrarUsuario(
                PerfilUsuario.EMPRESA, "Loja Dois", "222", "77", "emp2@r.com", "123", "Bairro");
        Cliente cli = (Cliente) controleUsuario.cadastrarUsuario(
                PerfilUsuario.USUARIO, "Samuel", "333", "77", "samuel@r.com", "123", "Rua A");
        Entregador ent = (Entregador) controleUsuario.cadastrarUsuario(
                PerfilUsuario.ENTREGADOR, "Oii", "444", "77", "oii@r.com", "123", "Moto");

        assertTrue(controleUsuario.listarClientesDaEmpresa(emp1.getId()).isEmpty());
        assertTrue(controleUsuario.listarEntregadoresDaEmpresa(emp1.getId()).isEmpty());

        controleUsuario.vincularClientePorCodigo(emp1.getId(), cli.getId());
        controleUsuario.vincularEntregadorPorCodigo(emp1.getId(), "1");
        assertEquals(1, controleUsuario.listarClientesDaEmpresa(emp1.getId()).size());
        assertEquals(1, controleUsuario.listarEntregadoresDaEmpresa(emp1.getId()).size());
        assertTrue(controleUsuario.listarClientesDaEmpresa(emp2.getId()).isEmpty());
        assertTrue(controleUsuario.listarEntregadoresDaEmpresa(emp2.getId()).isEmpty());

        assertThrows(IllegalArgumentException.class, () ->
                controleUsuario.vincularClientePorCodigo(emp1.getId(), cli.getId()));
        assertThrows(IllegalArgumentException.class, () ->
                controleUsuario.vincularEntregadorPorCodigo(emp1.getId(), "ENT-99"));

        controleUsuario.vincularClienteNaEmpresaPorCodigo(cli.getId(), "2");
        assertEquals(1, controleUsuario.listarClientesDaEmpresa(emp2.getId()).size());
        assertEquals(2, controleUsuario.listarEmpresasDoCliente(cli.getId()).size());

        ControleUsuario recarregado = new ControleUsuario(new RepositorioUsuario(pastaTemp));
        assertEquals(1, recarregado.listarClientesDaEmpresa(emp1.getId()).size());
        assertEquals(1, recarregado.listarClientesDaEmpresa(emp2.getId()).size());
        assertEquals(1, recarregado.listarEntregadoresDaEmpresa(emp1.getId()).size());
    }
}