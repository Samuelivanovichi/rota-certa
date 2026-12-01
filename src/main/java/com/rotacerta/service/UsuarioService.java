package com.rotacerta.service;

import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.model.Usuario;

import java.util.ArrayList;
import java.util.UUID;

// Controle de usuarios (empresas, clientes e entregadores) usando ArrayList e excecoes
public class UsuarioService {

    private PersistenciaCsvService persistencia;
    private ArrayList<Empresa> empresas = new ArrayList<>();
    private ArrayList<Cliente> clientes = new ArrayList<>();
    private ArrayList<Entregador> entregadores = new ArrayList<>();

    public UsuarioService(PersistenciaCsvService persistencia) {
        if (persistencia == null) {
            throw new IllegalArgumentException("Persistencia nao pode ser nula.");
        }
        this.persistencia = persistencia;
    }

    public void carregarDoDisco() {
        empresas.clear();
        clientes.clear();
        entregadores.clear();
        empresas.addAll(persistencia.carregarEmpresas());
        clientes.addAll(persistencia.carregarClientes());
        entregadores.addAll(persistencia.carregarEntregadores());
    }

    public void salvarTudo() {
        persistencia.salvarEmpresas(empresas);
        persistencia.salvarClientes(clientes);
        persistencia.salvarEntregadores(entregadores);
    }

    // Autentica usuario lancando excecao especifica igual ao padrao da disciplina
    public Usuario autenticar(String login, String senha)
            throws UsuarioNaoEncontradoException, SenhaIncorretaException {
        if (login == null || senha == null) {
            throw new UsuarioNaoEncontradoException("Informe login e senha.");
        }
        String limpo = login.trim();
        for (Usuario u : listarTodosUsuarios()) {
            if (u.getLogin().equalsIgnoreCase(limpo)) {
                if (u.getSenha().equals(senha)) {
                    return u;
                }
                throw new SenhaIncorretaException("A senha informada esta incorreta.");
            }
        }
        throw new UsuarioNaoEncontradoException("Nao foi encontrado um usuario com esse login.");
    }

    public boolean loginJaExiste(String login) {
        if (login == null) {
            return false;
        }
        String limpo = login.trim();
        for (Usuario u : listarTodosUsuarios()) {
            if (u.getLogin().equalsIgnoreCase(limpo)) {
                return true;
            }
        }
        return false;
    }

    public Empresa cadastrarEmpresa(String nome, String login, String senha, String cnpj, PontoMapa pontoBase)
            throws CadastroDuplicadoException {
        validarLoginDisponivel(login);
        String id = "EMP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Empresa nova = new Empresa(id, nome, login, senha, cnpj, pontoBase);
        empresas.add(nova);
        persistencia.salvarEmpresas(empresas);
        return nova;
    }

    public Cliente cadastrarCliente(String nome, String login, String senha, String telefone, PontoMapa pontoEndereco)
            throws CadastroDuplicadoException {
        return cadastrarCliente(nome, login, senha, telefone, pontoEndereco, null);
    }

    public Cliente cadastrarCliente(String nome, String login, String senha, String telefone,
                                    PontoMapa pontoEndereco, String empresaIdInicial)
            throws CadastroDuplicadoException {
        validarLoginDisponivel(login);
        String id = "CLI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codigoVinculo = gerarCodigoClienteUnico();
        ArrayList<String> vinculos = new ArrayList<>();
        if (empresaIdInicial != null && !empresaIdInicial.isBlank()) {
            vinculos.add(empresaIdInicial.trim());
        }

        Cliente novo = new Cliente(id, nome, login, senha, telefone, pontoEndereco, codigoVinculo, vinculos);
        clientes.add(novo);
        persistencia.salvarClientes(clientes);
        return novo;
    }

    public Entregador cadastrarEntregador(String nome, String login, String senha,
                                            TipoVeiculo veiculo, int capacidadeMaxima, String corRotaHex)
            throws CadastroDuplicadoException {
        return cadastrarEntregador(
                nome, login, senha, veiculo, veiculo.getRendimentoKmPorLitro(),
                capacidadeMaxima, corRotaHex, null);
    }

    public Entregador cadastrarEntregador(String nome, String login, String senha,
                                            TipoVeiculo veiculo, double consumoKmPorLitro,
                                            int capacidadeMaxima, String corRotaHex, String empresaIdInicial)
            throws CadastroDuplicadoException {
        validarLoginDisponivel(login);
        String id = "ENT-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codigoVinculo = gerarCodigoEntregadorUnico();
        ArrayList<String> vinculos = new ArrayList<>();
        if (empresaIdInicial != null && !empresaIdInicial.isBlank()) {
            vinculos.add(empresaIdInicial.trim());
        }

        Entregador novo = new Entregador(
                id, nome, login, senha, veiculo, consumoKmPorLitro,
                capacidadeMaxima, true, corRotaHex, codigoVinculo, vinculos);
        entregadores.add(novo);
        persistencia.salvarEntregadores(entregadores);
        return novo;
    }

    public Cliente vincularClientePorCodigo(String empresaId, String codigoCliente)
            throws UsuarioNaoEncontradoException, CadastroDuplicadoException {
        if (codigoCliente == null || codigoCliente.isBlank()) {
            throw new IllegalArgumentException("Digite o codigo do cliente (ex: CL-1010).");
        }
        String limpo = codigoCliente.trim().toUpperCase();
        Cliente encontrado = null;
        for (Cliente c : clientes) {
            if (c.getCodigoVinculo().equalsIgnoreCase(limpo)) {
                encontrado = c;
                break;
            }
        }
        if (encontrado == null) {
            throw new UsuarioNaoEncontradoException("Nenhum cliente encontrado com o codigo '" + limpo + "'.");
        }
        if (encontrado.isVinculadoAEmpresa(empresaId)) {
            throw new CadastroDuplicadoException(encontrado.getNome() + " ja esta na lista desta empresa.");
        }
        encontrado.vincularEmpresa(empresaId);
        persistencia.salvarClientes(clientes);
        return encontrado;
    }

    public void desvincularClienteDaEmpresa(String empresaId, String clienteId) {
        Cliente cli = buscarClientePorId(clienteId);
        if (cli != null) {
            cli.desvincularEmpresa(empresaId);
            persistencia.salvarClientes(clientes);
        }
    }

    public Entregador vincularEntregadorPorCodigo(String empresaId, String codigoEntregador)
            throws UsuarioNaoEncontradoException, CadastroDuplicadoException {
        if (codigoEntregador == null || codigoEntregador.isBlank()) {
            throw new IllegalArgumentException("Digite o codigo do entregador (ex: ENT-3030).");
        }
        String limpo = codigoEntregador.trim().toUpperCase();
        Entregador encontrado = null;
        for (Entregador e : entregadores) {
            if (e.getCodigoVinculo().equalsIgnoreCase(limpo)) {
                encontrado = e;
                break;
            }
        }
        if (encontrado == null) {
            throw new UsuarioNaoEncontradoException("Nenhum entregador encontrado com o codigo '" + limpo + "'.");
        }
        if (encontrado.isVinculadoAEmpresa(empresaId)) {
            throw new CadastroDuplicadoException(encontrado.getNome() + " ja esta na frota desta empresa.");
        }
        encontrado.vincularEmpresa(empresaId);
        persistencia.salvarEntregadores(entregadores);
        return encontrado;
    }

    public void desvincularEntregadorDaEmpresa(String empresaId, String entregadorId) {
        Entregador ent = buscarEntregadorPorId(entregadorId);
        if (ent != null) {
            ent.desvincularEmpresa(empresaId);
            persistencia.salvarEntregadores(entregadores);
        }
    }

    public void atualizarDisponibilidadeEntregador(String entregadorId, boolean disponivel)
            throws UsuarioNaoEncontradoException {
        Entregador entregador = buscarEntregadorPorId(entregadorId);
        if (entregador == null) {
            throw new UsuarioNaoEncontradoException("Entregador nao encontrado: " + entregadorId);
        }
        entregador.setDisponivel(disponivel);
        persistencia.salvarEntregadores(entregadores);
    }

    private String gerarCodigoClienteUnico() {
        String codigo;
        do {
            codigo = Cliente.gerarCodigoVinculoPadrao();
        } while (codigoClienteJaExiste(codigo));
        return codigo;
    }

    private boolean codigoClienteJaExiste(String codigo) {
        for (Cliente c : clientes) {
            if (c.getCodigoVinculo().equalsIgnoreCase(codigo)) {
                return true;
            }
        }
        return false;
    }

    private String gerarCodigoEntregadorUnico() {
        String codigo;
        do {
            codigo = Entregador.gerarCodigoVinculoPadrao();
        } while (codigoEntregadorJaExiste(codigo));
        return codigo;
    }

    private boolean codigoEntregadorJaExiste(String codigo) {
        for (Entregador e : entregadores) {
            if (e.getCodigoVinculo().equalsIgnoreCase(codigo)) {
                return true;
            }
        }
        return false;
    }

    private void validarLoginDisponivel(String login) throws CadastroDuplicadoException {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("O login e obrigatorio.");
        }
        if (loginJaExiste(login)) {
            throw new CadastroDuplicadoException("O login '" + login.trim() + "' ja esta cadastrado.");
        }
    }

    public ArrayList<Usuario> listarTodosUsuarios() {
        ArrayList<Usuario> todos = new ArrayList<>();
        todos.addAll(empresas);
        todos.addAll(entregadores);
        todos.addAll(clientes);
        return todos;
    }

    public ArrayList<Empresa> listarEmpresas() {
        return new ArrayList<>(empresas);
    }

    public ArrayList<Cliente> listarClientes() {
        return new ArrayList<>(clientes);
    }

    public ArrayList<Cliente> listarClientesDaEmpresa(String empresaId) {
        ArrayList<Cliente> lista = new ArrayList<>();
        for (Cliente c : clientes) {
            if (c.isVinculadoAEmpresa(empresaId)) {
                lista.add(c);
            }
        }
        return lista;
    }

    public ArrayList<Entregador> listarEntregadores() {
        return new ArrayList<>(entregadores);
    }

    public ArrayList<Entregador> listarEntregadoresDaEmpresa(String empresaId) {
        ArrayList<Entregador> lista = new ArrayList<>();
        for (Entregador e : entregadores) {
            if (e.isVinculadoAEmpresa(empresaId)) {
                lista.add(e);
            }
        }
        return lista;
    }

    public Empresa buscarEmpresaPorId(String id) {
        for (Empresa e : empresas) {
            if (e.getId().equals(id)) {
                return e;
            }
        }
        return null;
    }

    public Cliente buscarClientePorId(String id) {
        for (Cliente c : clientes) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    public Entregador buscarEntregadorPorId(String id) {
        for (Entregador e : entregadores) {
            if (e.getId().equals(id)) {
                return e;
            }
        }
        return null;
    }

    private ArrayList<String> lista(String... itens) {
        ArrayList<String> list = new ArrayList<>();
        for (String item : itens) {
            list.add(item);
        }
        return list;
    }

    public void carregarCenarioDemo(EncomendaService encomendaService) {
        if (encomendaService == null) {
            throw new IllegalArgumentException("EncomendaService obrigatorio.");
        }

        empresas.clear();
        entregadores.clear();
        clientes.clear();

        // 2 Empresas: Papelaria Vitoria (Centro) e Papelaria Kalunga (Shopping Boulevard)
        Empresa papelariaVitoria = new Empresa(
                "emp-1", "Papelaria Vitória", "vitoria", "123",
                "14.328.910/0001-45", MapaConquistaData.buscarPorIdObrigatorio(1));

        Empresa papelariaKalunga = new Empresa(
                "emp-2", "Papelaria Kalunga", "kalunga", "123",
                "43.283.811/0050-12", MapaConquistaData.buscarPorIdObrigatorio(3));

        empresas.add(papelariaVitoria);
        empresas.add(papelariaKalunga);

        // 5 Entregadores: 2 da Vitoria, 2 da Kalunga e 1 autonomo sem vinculo
        entregadores.add(new Entregador("ent-1", "Lucas Motoboy", "lucas", "123",
                TipoVeiculo.MOTO, 35.0, 6, true, "#2563EB", "ENT-1010", lista("emp-1")));
        entregadores.add(new Entregador("ent-2", "Carla Express", "carla", "123",
                TipoVeiculo.MOTO, 42.0, 6, true, "#15803D", "ENT-2020", lista("emp-1")));

        entregadores.add(new Entregador("ent-3", "Pedro Entregas", "pedro", "123",
                TipoVeiculo.CARRO, 11.5, 10, true, "#7E22CE", "ENT-3030", lista("emp-2")));
        entregadores.add(new Entregador("ent-4", "Mariana Duas Rodas", "mariana", "123",
                TipoVeiculo.MOTO, 38.0, 10, true, "#EA580C", "ENT-4040", lista("emp-2")));

        entregadores.add(new Entregador("ent-5", "Rafael Autônomo", "rafael", "123",
                TipoVeiculo.CARRO, 10.5, 10, true, "#DC2626", "ENT-5050", new ArrayList<>()));

        // 4 clientes da Papelaria Kalunga
        clientes.add(new Cliente("cli-1", "Ana Paula Silva", "ana", "123", "(77) 99911-1001",
                MapaConquistaData.buscarPorIdObrigatorio(5), "CL-1001", lista("emp-2")));
        clientes.add(new Cliente("cli-2", "Bruno Oliveira", "bruno", "123", "(77) 99911-1002",
                MapaConquistaData.buscarPorIdObrigatorio(4), "CL-1002", lista("emp-2")));
        clientes.add(new Cliente("cli-3", "Camila Santos", "camila", "123", "(77) 99911-1003",
                MapaConquistaData.buscarPorIdObrigatorio(13), "CL-1003", lista("emp-2")));
        clientes.add(new Cliente("cli-4", "Diego Ferreira", "diego", "123", "(77) 99911-1004",
                MapaConquistaData.buscarPorIdObrigatorio(14), "CL-1004", lista("emp-2")));

        // 2 clientes da Papelaria Vitoria
        clientes.add(new Cliente("cli-5", "Eduarda Costa", "eduarda", "123", "(77) 99911-1005",
                MapaConquistaData.buscarPorIdObrigatorio(16), "CL-1005", lista("emp-1")));
        clientes.add(new Cliente("cli-6", "Felipe Almeida", "felipe", "123", "(77) 99911-1006",
                MapaConquistaData.buscarPorIdObrigatorio(19), "CL-1006", lista("emp-1")));

        // 2 clientes cadastrados nas duas lojas
        clientes.add(new Cliente("cli-7", "Gabriela Rocha", "gabriela", "123", "(77) 99911-1007",
                MapaConquistaData.buscarPorIdObrigatorio(6), "CL-1007", lista("emp-1", "emp-2")));
        clientes.add(new Cliente("cli-8", "Henrique Lima", "henrique", "123", "(77) 99911-1008",
                MapaConquistaData.buscarPorIdObrigatorio(11), "CL-1008", lista("emp-1", "emp-2")));

        // 4 clientes sem loja vinculada ainda (para adicionar pelo codigo CL-XXXX)
        clientes.add(new Cliente("cli-9", "Isabela Souza", "isabela", "123", "(77) 99911-1009",
                MapaConquistaData.buscarPorIdObrigatorio(2), "CL-1009", new ArrayList<>()));
        clientes.add(new Cliente("cli-10", "João Pedro Nunes", "joao", "123", "(77) 99911-1010",
                MapaConquistaData.buscarPorIdObrigatorio(23), "CL-1010", new ArrayList<>()));
        clientes.add(new Cliente("cli-11", "Karina Ribeiro", "karina", "123", "(77) 99911-1011",
                MapaConquistaData.buscarPorIdObrigatorio(12), "CL-1011", new ArrayList<>()));
        clientes.add(new Cliente("cli-12", "Leonardo Teixeira", "leonardo", "123", "(77) 99911-1012",
                MapaConquistaData.buscarPorIdObrigatorio(20), "CL-1012", new ArrayList<>()));

        ArrayList<Encomenda> encomendasDemo = new ArrayList<>();
        // Pedidos da Papelaria Vitoria
        encomendasDemo.add(new Encomenda("enc-1", "Caixa Lápis de Cor 36 Cores", "RC-1001", "emp-1", "cli-5", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-2", "Kit Desenho Técnico e Régua", "RC-1002", "emp-1", "cli-6", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-3", "Agenda Executiva Capa Dura", "RC-1003", "emp-1", "cli-7", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-4", "Quadro Branco Portátil", "RC-1004", "emp-1", "cli-8", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-5", "Envelope Pardo Kraft A4", "RC-1005", "emp-1", "cli-5", null, StatusEntrega.AGUARDANDO_CONFIRMACAO, false));

        // Pedidos da Papelaria Kalunga
        encomendasDemo.add(new Encomenda("enc-6", "Caixa Papel Sulfite A4", "RC-2001", "emp-2", "cli-1", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-7", "Kit Cadernos Universitários", "RC-2002", "emp-2", "cli-2", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-8", "Mochila Notebook Executiva", "RC-2003", "emp-2", "cli-3", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-9", "Calculadora Científica Escolar", "RC-2004", "emp-2", "cli-4", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-10", "Kit Canetas Coloridas Gel", "RC-2005", "emp-2", "cli-7", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-11", "Pasta Sanfonada 12 Divisórias", "RC-2006", "emp-2", "cli-8", null, StatusEntrega.CONFIRMADA, false));

        salvarTudo();
        encomendaService.substituirTodas(encomendasDemo);
    }
}
