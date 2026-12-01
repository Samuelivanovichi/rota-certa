package com.rotacerta.service;

import com.rotacerta.exception.CadastroDuplicadoException;
import com.rotacerta.exception.SenhaIncorretaException;
import com.rotacerta.exception.UsuarioNaoEncontradoException;
import com.rotacerta.model.BairroConquista;
import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.model.TurnoEntrega;
import com.rotacerta.model.Usuario;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

// Controla cadastro, login e vinculo de empresas, clientes e entregadores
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

    public Empresa cadastrarEmpresa(String nome, String login, String senha, String cnpj,
                                    String endereco, BairroConquista bairro)
            throws CadastroDuplicadoException {
        validarLoginDisponivel(login);
        String id = "EMP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Empresa nova = new Empresa(id, nome, login, senha, cnpj, endereco, bairro);
        empresas.add(nova);
        persistencia.salvarEmpresas(empresas);
        return nova;
    }

    public Cliente cadastrarCliente(String nome, String login, String senha, String telefone,
                                    String endereco, BairroConquista bairro, String empresaIdInicial)
            throws CadastroDuplicadoException {
        validarLoginDisponivel(login);
        String id = "CLI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codigoVinculo = gerarCodigoClienteUnico();
        ArrayList<String> vinculos = new ArrayList<>();
        if (empresaIdInicial != null && !empresaIdInicial.isBlank()) {
            vinculos.add(empresaIdInicial.trim());
        }

        Cliente novo = new Cliente(id, nome, login, senha, telefone, endereco, bairro, codigoVinculo, vinculos);
        clientes.add(novo);
        persistencia.salvarClientes(clientes);
        return novo;
    }

    public Entregador cadastrarEntregador(String nome, String login, String senha,
                                            TipoVeiculo veiculo, double consumoKmPorLitro,
                                            int capacidadeMaxima, String empresaIdInicial)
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
                capacidadeMaxima, true, codigoVinculo, vinculos);
        entregadores.add(novo);
        persistencia.salvarEntregadores(entregadores);
        return novo;
    }

    public Cliente vincularClientePorCodigo(String empresaId, String codigoCliente)
            throws UsuarioNaoEncontradoException, CadastroDuplicadoException {
        if (codigoCliente == null || codigoCliente.isBlank()) {
            throw new IllegalArgumentException("Digite o codigo do cliente (ex: CL-1009).");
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
            throw new CadastroDuplicadoException(encontrado.getNome() + " ja esta cadastrado nesta empresa.");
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
            throw new IllegalArgumentException("Digite o codigo do entregador (ex: ENT-5050).");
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
            throw new CadastroDuplicadoException(encontrado.getNome() + " ja faz parte da frota desta empresa.");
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
            throw new CadastroDuplicadoException("O login '" + login.trim() + "' ja esta sendo usado.");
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

    // Carrega cenario pronto para demonstracao: 2 papelarias, 5 entregadores e 12 clientes
    public void carregarCenarioDemo(EncomendaService encomendaService) {
        if (encomendaService == null) {
            throw new IllegalArgumentException("EncomendaService obrigatorio.");
        }

        empresas.clear();
        entregadores.clear();
        clientes.clear();

        empresas.add(new Empresa("emp-1", "Papelaria Vitória", "vitoria", "123",
                "14.328.910/0001-45", "Praça Tancredo Neves, 45", BairroConquista.CENTRO));
        empresas.add(new Empresa("emp-2", "Papelaria Kalunga", "kalunga", "123",
                "43.283.811/0050-12", "Av. Olívia Flores, 2500 - Boulevard", BairroConquista.CANDEIAS));

        // 2 da Vitoria, 2 da Kalunga e 1 autonomo
        entregadores.add(new Entregador("ent-1", "Lucas Motoboy", "lucas", "123",
                TipoVeiculo.MOTO, 35.0, 6, true, "ENT-1010", lista("emp-1")));
        entregadores.add(new Entregador("ent-2", "Carla Express", "carla", "123",
                TipoVeiculo.MOTO, 42.0, 6, true, "ENT-2020", lista("emp-1")));
        entregadores.add(new Entregador("ent-3", "Pedro Entregas", "pedro", "123",
                TipoVeiculo.CARRO, 11.5, 10, true, "ENT-3030", lista("emp-2")));
        entregadores.add(new Entregador("ent-4", "Mariana Duas Rodas", "mariana", "123",
                TipoVeiculo.MOTO, 38.0, 8, true, "ENT-4040", lista("emp-2")));
        entregadores.add(new Entregador("ent-5", "Rafael Autônomo", "rafael", "123",
                TipoVeiculo.CARRO, 10.5, 10, true, "ENT-5050", new ArrayList<>()));

        // 4 clientes somente na Papelaria Kalunga
        clientes.add(new Cliente("cli-1", "Ana Paula Silva", "ana", "123", "(77) 99911-1001",
                "Rua Braulino Santos, 120", BairroConquista.CANDEIAS, "CL-1001", lista("emp-2")));
        clientes.add(new Cliente("cli-2", "Bruno Oliveira", "bruno", "123", "(77) 99911-1002",
                "Estrada do Bem Querer, 310", BairroConquista.UNIVERSIDADE, "CL-1002", lista("emp-2")));
        clientes.add(new Cliente("cli-3", "Camila Santos", "camila", "123", "(77) 99911-1003",
                "Rua das Palmeiras, 88", BairroConquista.PRIMAVERA, "CL-1003", lista("emp-2")));
        clientes.add(new Cliente("cli-4", "Diego Ferreira", "diego", "123", "(77) 99911-1004",
                "Rua Humberto Campos, 405", BairroConquista.ALTO_MARON, "CL-1004", lista("emp-2")));

        // 2 clientes somente na Papelaria Vitoria
        clientes.add(new Cliente("cli-5", "Eduarda Costa", "eduarda", "123", "(77) 99911-1005",
                "Av. Alagoas, 512", BairroConquista.BRASIL, "CL-1005", lista("emp-1")));
        clientes.add(new Cliente("cli-6", "Felipe Almeida", "felipe", "123", "(77) 99911-1006",
                "Av. Guanambi, 290", BairroConquista.PATAGONIA, "CL-1006", lista("emp-1")));

        // 2 clientes cadastrados nas duas papelarias
        clientes.add(new Cliente("cli-7", "Gabriela Rocha", "gabriela", "123", "(77) 99911-1007",
                "Rua Siqueira Campos, 640", BairroConquista.RECREIO, "CL-1007", lista("emp-1", "emp-2")));
        clientes.add(new Cliente("cli-8", "Henrique Lima", "henrique", "123", "(77) 99911-1008",
                "Av. Gilenilda Alves, 175", BairroConquista.BOA_VISTA, "CL-1008", lista("emp-1", "emp-2")));

        // 4 clientes sem vinculo (para demonstrar cadastro pelo codigo CL-1009 a CL-1012)
        clientes.add(new Cliente("cli-9", "Isabela Souza", "isabela", "123", "(77) 99911-1009",
                "Av. Olívia Flores, 980", BairroConquista.CANDEIAS, "CL-1009", new ArrayList<>()));
        clientes.add(new Cliente("cli-10", "João Pedro Nunes", "joao", "123", "(77) 99911-1010",
                "Rua da Lagoa, 54", BairroConquista.LAGOA_DAS_BATEIAS, "CL-1010", new ArrayList<>()));
        clientes.add(new Cliente("cli-11", "Karina Ribeiro", "karina", "123", "(77) 99911-1011",
                "Caminho 14, Casa 22", BairroConquista.URBIS_VI, "CL-1011", new ArrayList<>()));
        clientes.add(new Cliente("cli-12", "Leonardo Teixeira", "leonardo", "123", "(77) 99911-1012",
                "Av. Brumado, 730", BairroConquista.IBIRAPUERA, "CL-1012", new ArrayList<>()));

        LocalDate hoje = LocalDate.now();
        LocalDate ontem = hoje.minusDays(1);

        ArrayList<Encomenda> encomendasDemo = new ArrayList<>();

        // Pedidos da Papelaria Vitoria
        encomendasDemo.add(new Encomenda("enc-1", "Caixa Lápis de Cor 36 Cores", "RC-1001",
                "emp-1", "cli-5", null, hoje, TurnoEntrega.MANHA, StatusEntrega.CONFIRMADA,
                "Deixar na portaria com o porteiro", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Vitória", "Cliente confirmou presença para Manhã")));

        encomendasDemo.add(new Encomenda("enc-2", "Kit Desenho Técnico e Régua", "RC-1002",
                "emp-1", "cli-6", null, hoje, TurnoEntrega.MANHA, StatusEntrega.AGUARDANDO_CONFIRMACAO,
                "", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Vitória - aguardando confirmação")));

        encomendasDemo.add(new Encomenda("enc-3", "Agenda Executiva Capa Dura", "RC-1003",
                "emp-1", "cli-7", null, hoje, TurnoEntrega.TARDE, StatusEntrega.REAGENDADA,
                "Só estarei em casa à tarde", false, 1, 0,
                lista("Pedido cadastrado para Manhã", "Cliente avisou ausência na Manhã e reagendou para Tarde (1 viagem evitada)")));

        encomendasDemo.add(new Encomenda("enc-4", "Quadro Branco Portátil", "RC-1004",
                "emp-1", "cli-8", null, hoje, TurnoEntrega.TARDE, StatusEntrega.CONFIRMADA,
                "Entregar na recepção", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Vitória", "Cliente confirmou presença para Tarde")));

        encomendasDemo.add(new Encomenda("enc-5", "Envelope Pardo Kraft A4", "RC-1005",
                "emp-1", "cli-5", "ent-1", ontem, TurnoEntrega.MANHA, StatusEntrega.ENTREGUE,
                "Recebido pela própria cliente", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Vitória", "Presença confirmada", "Entregue por Lucas Motoboy")));

        // Pedidos da Papelaria Kalunga
        encomendasDemo.add(new Encomenda("enc-6", "Caixa Papel Sulfite A4", "RC-2001",
                "emp-2", "cli-1", null, hoje, TurnoEntrega.MANHA, StatusEntrega.CONFIRMADA,
                "Casa de esquina portão cinza", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Kalunga", "Cliente confirmou presença para Manhã")));

        encomendasDemo.add(new Encomenda("enc-7", "Kit Cadernos Universitários", "RC-2002",
                "emp-2", "cli-2", null, hoje, TurnoEntrega.MANHA, StatusEntrega.CONFIRMADA,
                "Entregar na portaria do bloco", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Kalunga", "Cliente confirmou presença para Manhã")));

        encomendasDemo.add(new Encomenda("enc-8", "Mochila Notebook Executiva", "RC-2003",
                "emp-2", "cli-3", null, hoje, TurnoEntrega.TARDE, StatusEntrega.AGUARDANDO_CONFIRMACAO,
                "", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Kalunga - aguardando confirmação")));

        encomendasDemo.add(new Encomenda("enc-9", "Calculadora Científica Escolar", "RC-2004",
                "emp-2", "cli-4", null, hoje, TurnoEntrega.TARDE, StatusEntrega.REAGENDADA,
                "Trabalho de manhã, recebo à tarde", false, 1, 0,
                lista("Pedido cadastrado para Manhã", "Cliente avisou ausência e reagendou para Tarde (1 viagem evitada)")));

        encomendasDemo.add(new Encomenda("enc-10", "Kit Canetas Coloridas Gel", "RC-2005",
                "emp-2", "cli-7", null, hoje, TurnoEntrega.MANHA, StatusEntrega.CONFIRMADA,
                "Ligar ao chegar", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Kalunga", "Cliente confirmou presença para Manhã")));

        encomendasDemo.add(new Encomenda("enc-11", "Pasta Sanfonada 12 Divisórias", "RC-2006",
                "emp-2", "cli-8", null, hoje, TurnoEntrega.TARDE, StatusEntrega.AGUARDANDO_CONFIRMACAO,
                "", false, 0, 0,
                lista("Pedido cadastrado pela Papelaria Kalunga - aguardando confirmação")));

        salvarTudo();
        encomendaService.substituirTodas(encomendasDemo);
    }
}
