package com.rotacerta.service;

import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.IUsuario;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.RepositorioUsuario;
import com.rotacerta.model.Usuario;

import java.util.ArrayList;

public class ControleUsuario {
    private IUsuario repositorio;
    private ArrayList<Usuario> listaUsuarios;

    public ControleUsuario() {
        this(new RepositorioUsuario());
    }

    public ControleUsuario(IUsuario repositorio) {
        this.repositorio = repositorio;
        ArrayList<Usuario> carregados = repositorio.listarTodos();
        this.listaUsuarios = carregados == null ? new ArrayList<>() : new ArrayList<>(carregados);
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
        if (senha == null || senha.isBlank()) {
            throw new SenhaIncorretaException("Informe a senha.");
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
                if (docSalvo.isBlank()) {
                    throw new IllegalArgumentException(
                            "Esta conta não possui CPF/CNPJ cadastrado para recuperação automática.");
                }
                if (docInformado.isBlank() || !docSalvo.equals(docInformado)) {
                    throw new IllegalArgumentException("CPF/CNPJ não confere com o cadastro.");
                }
                usuario.setSenha(novaSenha.trim());
                salvar();
                return;
            }
        }
        throw new UsuarioNaoEncontradoException("E-mail não encontrado.");
    }

    private String gerarProximoId(PerfilUsuario perfil) {
        String prefixo = perfil == PerfilUsuario.USUARIO ? "CLI-"
                : (perfil == PerfilUsuario.EMPRESA ? "EMP-" : "ENT-");
        int maior = 0;
        for (Usuario u : listaUsuarios) {
            if (u.getId().startsWith(prefixo)) {
                try {
                    int num = Integer.parseInt(u.getId().substring(prefixo.length()));
                    if (num > maior) maior = num;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return prefixo + (maior + 1);
    }

    public Usuario cadastrarUsuario(PerfilUsuario perfil, String nome, String documento,
                                    String telefone, String email, String senha, String enderecoOuVeiculo)
            throws CadastroDuplicadoException {
        if (perfil == null) {
            throw new IllegalArgumentException("Selecione o tipo de conta.");
        }
        if (email == null || !email.trim().contains("@")) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
        for (Usuario usuario : listaUsuarios) {
            if (usuario.getEmail().equalsIgnoreCase(email.trim())) {
                throw new CadastroDuplicadoException("E-mail já cadastrado: " + email.trim());
            }
        }

        String id = gerarProximoId(perfil);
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
        cliente.adicionarPessoaAutorizada(pessoa);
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
        throw new IllegalArgumentException("Pessoa autorizada não encontrada.");
    }

    public void removerPessoaAutorizada(String clienteId, String pessoaId) {
        Cliente cliente = buscarClientePorId(clienteId);
        if (cliente == null) return;
        if (cliente.removerPessoaAutorizadaPorId(pessoaId)) {
            salvar();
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