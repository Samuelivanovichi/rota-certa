package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.RepositorioUsuario;
import com.rotacerta.model.Usuario;

import java.util.ArrayList;

// Controla login, cadastro, recuperacao de senha e pessoas autorizadas
public class ControleUsuario {
    private RepositorioUsuario repo;
    private ArrayList<Usuario> listaUsuarios;

    public ControleUsuario() {
        this(new RepositorioUsuario());
    }

    public ControleUsuario(RepositorioUsuario repo) {
        this.repo = repo;
        this.listaUsuarios = repo.listarTodos();
    }

    public boolean existeBaseSalva() { return repo.existeBaseSalva(); }

    public void salvar() { repo.salvarTodos(listaUsuarios); }

    public void substituirTodos(ArrayList<Usuario> novos) {
        listaUsuarios = new ArrayList<>(novos);
        salvar();
    }

    public Usuario login(String email, String senha)
            throws UsuarioNaoEncontradoException, SenhaIncorretaException {
        if (email == null || email.isBlank()) {
            throw new UsuarioNaoEncontradoException("Informe o e-mail.");
        }
        for (Usuario u : listaUsuarios) {
            if (u.getEmail().equalsIgnoreCase(email.trim())) {
                if (u.getSenha().equals(senha)) return u;
                throw new SenhaIncorretaException("Senha incorreta.");
            }
        }
        throw new UsuarioNaoEncontradoException("Conta não encontrada: " + email.trim());
    }

    public void recuperarSenha(String email, String documento, String novaSenha)
            throws UsuarioNaoEncontradoException {
        if (novaSenha == null || novaSenha.isBlank()) {
            throw new IllegalArgumentException("Informe a nova senha.");
        }
        String docInformado = documento == null ? "" : documento.replaceAll("[^0-9]", "");
        for (Usuario u : listaUsuarios) {
            if (u.getEmail().equalsIgnoreCase(email.trim())) {
                String docSalvo = u.getDocumento().replaceAll("[^0-9]", "");
                if (!docSalvo.isBlank() && !docSalvo.equals(docInformado)) {
                    throw new IllegalArgumentException("CPF/CNPJ não confere com o cadastro.");
                }
                u.setSenha(novaSenha.trim());
                salvar();
                return;
            }
        }
        throw new UsuarioNaoEncontradoException("E-mail não encontrado.");
    }

    public Usuario cadastrarUsuario(PerfilUsuario perfil, String nome, String doc,
                                    String tel, String email, String senha, String extra)
            throws CadastroDuplicadoException {
        if (perfil == null) throw new IllegalArgumentException("Selecione o tipo de conta.");
        if (email == null || !email.contains("@")) throw new IllegalArgumentException("E-mail inválido.");
        for (Usuario u : listaUsuarios) {
            if (u.getEmail().equalsIgnoreCase(email.trim())) {
                throw new CadastroDuplicadoException("E-mail já cadastrado: " + email.trim());
            }
        }
        String id = perfil.name().substring(0, 3) + "-" + (listaUsuarios.size() + 1);
        Usuario novo;
        if (perfil == PerfilUsuario.USUARIO) {
            novo = new Cliente(id, nome, doc, tel, email, senha, extra);
        } else if (perfil == PerfilUsuario.EMPRESA) {
            novo = new Empresa(id, nome, doc, tel, email, senha, extra);
        } else {
            novo = new Entregador(id, nome, doc, tel, email, senha, extra, true);
        }
        listaUsuarios.add(novo);
        salvar();
        return novo;
    }

    public PessoaAutorizada adicionarPessoaAutorizada(String clienteId, String nome,
                                                      String parentesco, String doc, String tel) {
        Cliente c = buscarClientePorId(clienteId);
        if (c == null) throw new IllegalArgumentException("Cliente não encontrado.");
        String id = "AUT-" + (c.getPessoasAutorizadas().size() + 1) + "-" + System.currentTimeMillis() % 1000;
        PessoaAutorizada pa = new PessoaAutorizada(id, nome, parentesco, doc, tel);
        c.getPessoasAutorizadas().add(pa);
        salvar();
        return pa;
    }

    public void editarPessoaAutorizada(String clienteId, String pessoaId, String nome,
                                       String parentesco, String doc, String tel) {
        Cliente c = buscarClientePorId(clienteId);
        if (c == null) throw new IllegalArgumentException("Cliente não encontrado.");
        for (PessoaAutorizada pa : c.getPessoasAutorizadas()) {
            if (pa.getId().equals(pessoaId)) {
                pa.setNome(nome);
                pa.setParentesco(parentesco);
                pa.setDocumento(doc);
                pa.setTelefone(tel);
                salvar();
                return;
            }
        }
    }

    public void removerPessoaAutorizada(String clienteId, String pessoaId) {
        Cliente c = buscarClientePorId(clienteId);
        if (c == null) return;
        for (int i = 0; i < c.getPessoasAutorizadas().size(); i++) {
            if (c.getPessoasAutorizadas().get(i).getId().equals(pessoaId)) {
                c.getPessoasAutorizadas().remove(i);
                salvar();
                return;
            }
        }
    }

    public void alternarDisponibilidadeEntregador(String id) {
        Entregador e = buscarEntregadorPorId(id);
        if (e != null) {
            e.setDisponivel(!e.isDisponivel());
            salvar();
        }
    }

    public ArrayList<Usuario> listarTodos() { return new ArrayList<>(listaUsuarios); }

    public ArrayList<Cliente> listarClientes() {
        ArrayList<Cliente> lista = new ArrayList<>();
        for (Usuario u : listaUsuarios) if (u instanceof Cliente) lista.add((Cliente) u);
        return lista;
    }

    public ArrayList<Entregador> listarEntregadores() {
        ArrayList<Entregador> lista = new ArrayList<>();
        for (Usuario u : listaUsuarios) if (u instanceof Entregador) lista.add((Entregador) u);
        return lista;
    }

    public Usuario buscarPorId(String id) {
        for (Usuario u : listaUsuarios) if (u.getId().equals(id)) return u;
        return null;
    }

    public Cliente buscarClientePorId(String id) {
        Usuario u = buscarPorId(id);
        return u instanceof Cliente ? (Cliente) u : null;
    }

    public Entregador buscarEntregadorPorId(String id) {
        Usuario u = buscarPorId(id);
        return u instanceof Entregador ? (Entregador) u : null;
    }

    public String buscarNomePorId(String id) {
        Usuario u = buscarPorId(id);
        return u == null ? "Não atribuído" : u.getNome();
    }
}
