package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.RepositorioUsuario;
import com.rotacerta.model.Usuario;

import java.util.ArrayList;

public class ControleUsuario {
    private RepositorioUsuario repositorio;
    private ArrayList<Usuario> listaUsuarios;

    public ControleUsuario() {
        this(new RepositorioUsuario());
    }

    public ControleUsuario(RepositorioUsuario repositorio) {
        this.repositorio = repositorio;
        this.listaUsuarios = repositorio.listarTodos();
    }

    public boolean existeBaseSalva() {
        return repositorio.existeBaseSalva();
    }

    public void salvar() {
        repositorio.salvarTodos(listaUsuarios);
    }

    public void substituirTodos(ArrayList<Usuario> novosUsuarios) {
        listaUsuarios = new ArrayList<>(novosUsuarios);
        salvar();
    }

    public Usuario login(String email, String senha)
            throws UsuarioNaoEncontradoException, SenhaIncorretaException {
        if (email == null || email.isBlank()) {
            throw new UsuarioNaoEncontradoException("Informe o e-mail.");
        }
        for (Usuario usuario : listaUsuarios) {
            if (usuario.getEmail().equalsIgnoreCase(email.trim())) {
                if (usuario.getSenha().equals(senha)) {
                    return usuario;
                }
                throw new SenhaIncorretaException("Senha incorreta.");
            }
        }
        throw new UsuarioNaoEncontradoException("Conta não encontrada: " + email.trim());
    }

    public void recuperarSenha(String email, String documento, String novaSenha)
            throws UsuarioNaoEncontradoException {
        if (email == null || email.isBlank()) {
            throw new UsuarioNaoEncontradoException("Informe o e-mail.");
        }
        if (novaSenha == null || novaSenha.isBlank()) {
            throw new IllegalArgumentException("Informe a nova senha.");
        }
        String docInformado = documento == null ? "" : documento.replaceAll("[^0-9]", "");
        for (Usuario usuario : listaUsuarios) {
            if (usuario.getEmail().equalsIgnoreCase(email.trim())) {
                String docSalvo = usuario.getDocumento().replaceAll("[^0-9]", "");
                if (!docSalvo.isBlank() && !docSalvo.equals(docInformado)) {
                    throw new IllegalArgumentException("CPF/CNPJ não confere com o cadastro.");
                }
                usuario.setSenha(novaSenha.trim());
                salvar();
                return;
            }
        }
        throw new UsuarioNaoEncontradoException("E-mail não encontrado.");
    }

    public Usuario cadastrarUsuario(PerfilUsuario perfil, String nome, String documento,
                                    String telefone, String email, String senha, String enderecoOuVeiculo)
            throws CadastroDuplicadoException {
        if (perfil == null) {
            throw new IllegalArgumentException("Selecione o tipo de conta.");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
        for (Usuario usuario : listaUsuarios) {
            if (usuario.getEmail().equalsIgnoreCase(email.trim())) {
                throw new CadastroDuplicadoException("E-mail já cadastrado: " + email.trim());
            }
        }

        String id = perfil.name().substring(0, 3) + "-" + (listaUsuarios.size() + 1);
        Usuario novoUsuario;
        if (perfil == PerfilUsuario.USUARIO) {
            novoUsuario = new Cliente(id, nome, documento, telefone, email, senha, enderecoOuVeiculo);
        } else if (perfil == PerfilUsuario.EMPRESA) {
            novoUsuario = new Empresa(id, nome, documento, telefone, email, senha, enderecoOuVeiculo);
        } else {
            novoUsuario = new Entregador(id, nome, documento, telefone, email, senha, enderecoOuVeiculo, true);
        }
        listaUsuarios.add(novoUsuario);
        salvar();
        return novoUsuario;
    }

    public PessoaAutorizada adicionarPessoaAutorizada(String clienteId, String nome,
                                                      String parentesco, String documento, String telefone) {
        Cliente cliente = buscarClientePorId(clienteId);
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente não encontrado.");
        }
        String id = "AUT-" + (cliente.getPessoasAutorizadas().size() + 1) + "-" + (System.currentTimeMillis() % 1000);
        PessoaAutorizada pessoa = new PessoaAutorizada(id, nome, parentesco, documento, telefone);
        cliente.getPessoasAutorizadas().add(pessoa);
        salvar();
        return pessoa;
    }

    public void editarPessoaAutorizada(String clienteId, String pessoaId, String nome,
                                       String parentesco, String documento, String telefone) {
        Cliente cliente = buscarClientePorId(clienteId);
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente não encontrado.");
        }
        for (PessoaAutorizada pessoa : cliente.getPessoasAutorizadas()) {
            if (pessoa.getId().equals(pessoaId)) {
                pessoa.setNome(nome);
                pessoa.setParentesco(parentesco);
                pessoa.setDocumento(documento);
                pessoa.setTelefone(telefone);
                salvar();
                return;
            }
        }
    }

    public void removerPessoaAutorizada(String clienteId, String pessoaId) {
        Cliente cliente = buscarClientePorId(clienteId);
        if (cliente == null) return;
        for (int i = 0; i < cliente.getPessoasAutorizadas().size(); i++) {
            if (cliente.getPessoasAutorizadas().get(i).getId().equals(pessoaId)) {
                cliente.getPessoasAutorizadas().remove(i);
                salvar();
                return;
            }
        }
    }

    public void alternarDisponibilidadeEntregador(String entregadorId) {
        Entregador entregador = buscarEntregadorPorId(entregadorId);
        if (entregador != null) {
            entregador.setDisponivel(!entregador.isDisponivel());
            salvar();
        }
    }

    public ArrayList<Usuario> listarTodos() {
        return new ArrayList<>(listaUsuarios);
    }

    public ArrayList<Cliente> listarClientes() {
        ArrayList<Cliente> clientes = new ArrayList<>();
        for (Usuario usuario : listaUsuarios) {
            if (usuario instanceof Cliente) clientes.add((Cliente) usuario);
        }
        return clientes;
    }

    public ArrayList<Entregador> listarEntregadores() {
        ArrayList<Entregador> entregadores = new ArrayList<>();
        for (Usuario usuario : listaUsuarios) {
            if (usuario instanceof Entregador) entregadores.add((Entregador) usuario);
        }
        return entregadores;
    }

    public Usuario buscarPorId(String id) {
        if (id == null) return null;
        for (Usuario usuario : listaUsuarios) {
            if (usuario.getId().equals(id)) return usuario;
        }
        return null;
    }

    public Cliente buscarClientePorId(String id) {
        Usuario usuario = buscarPorId(id);
        return usuario instanceof Cliente ? (Cliente) usuario : null;
    }

    public Entregador buscarEntregadorPorId(String id) {
        Usuario usuario = buscarPorId(id);
        return usuario instanceof Entregador ? (Entregador) usuario : null;
    }

    public String buscarNomePorId(String id) {
        Usuario usuario = buscarPorId(id);
        return usuario == null ? "Não atribuído" : usuario.getNome();
    }
}
