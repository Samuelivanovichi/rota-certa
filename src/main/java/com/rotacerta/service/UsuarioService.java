package com.rotacerta.service;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Encomenda;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.PontoMapa;
import com.rotacerta.model.StatusEntrega;
import com.rotacerta.model.TipoVeiculo;
import com.rotacerta.model.Usuario;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Controla o cadastro, login e vínculo de clientes e entregadores nas empresas.
 */
public class UsuarioService {

    private final PersistenciaCsvService persistencia;
    private final List<Empresa> empresas = new ArrayList<>();
    private final List<Cliente> clientes = new ArrayList<>();
    private final List<Entregador> entregadores = new ArrayList<>();

    public UsuarioService(PersistenciaCsvService persistencia) {
        if (persistencia == null) {
            throw new IllegalArgumentException("Serviço de persistência não pode ser nulo.");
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

    public Optional<Usuario> autenticar(String login, String senha) {
        if (login == null || senha == null) {
            return Optional.empty();
        }
        String limpo = login.trim();
        for (Usuario u : listarTodosUsuarios()) {
            if (u.getLogin().equalsIgnoreCase(limpo) && u.getSenha().equals(senha)) {
                return Optional.of(u);
            }
        }
        return Optional.empty();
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

    public Empresa cadastrarEmpresa(String nome, String login, String senha, String cnpj, PontoMapa pontoBase) {
        validarLoginDisponivel(login);
        String id = "EMP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Empresa nova = new Empresa(id, nome, login, senha, cnpj, pontoBase);
        empresas.add(nova);
        persistencia.salvarEmpresas(empresas);
        return nova;
    }

    public Cliente cadastrarCliente(String nome, String login, String senha, String telefone, PontoMapa pontoEndereco) {
        return cadastrarCliente(nome, login, senha, telefone, pontoEndereco, null);
    }

    public Cliente cadastrarCliente(
            String nome,
            String login,
            String senha,
            String telefone,
            PontoMapa pontoEndereco,
            String empresaIdInicial) {
        validarLoginDisponivel(login);
        String id = "CLI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codigoVinculo = gerarCodigoClienteUnico();
        Set<String> vinculos = (empresaIdInicial != null && !empresaIdInicial.isBlank())
                ? Set.of(empresaIdInicial.trim())
                : Set.of();

        Cliente novo = new Cliente(id, nome, login, senha, telefone, pontoEndereco, codigoVinculo, vinculos);
        clientes.add(novo);
        persistencia.salvarClientes(clientes);
        return novo;
    }

    public Entregador cadastrarEntregador(
            String nome,
            String login,
            String senha,
            TipoVeiculo veiculo,
            int capacidadeMaxima,
            String corRotaHex) {
        return cadastrarEntregador(
                nome, login, senha, veiculo, veiculo.getRendimentoKmPorLitro(),
                capacidadeMaxima, corRotaHex, null);
    }

    public Entregador cadastrarEntregador(
            String nome,
            String login,
            String senha,
            TipoVeiculo veiculo,
            double consumoKmPorLitro,
            int capacidadeMaxima,
            String corRotaHex,
            String empresaIdInicial) {
        validarLoginDisponivel(login);
        String id = "ENT-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String codigoVinculo = gerarCodigoEntregadorUnico();
        Set<String> vinculos = (empresaIdInicial != null && !empresaIdInicial.isBlank())
                ? Set.of(empresaIdInicial.trim())
                : Set.of();

        Entregador novo = new Entregador(
                id, nome, login, senha, veiculo, consumoKmPorLitro,
                capacidadeMaxima, true, corRotaHex, codigoVinculo, vinculos);
        entregadores.add(novo);
        persistencia.salvarEntregadores(entregadores);
        return novo;
    }

    public Cliente vincularClientePorCodigo(String empresaId, String codigoCliente) {
        if (codigoCliente == null || codigoCliente.isBlank()) {
            throw new IllegalArgumentException("Digite o código do cliente (ex: CL-1010).");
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
            throw new IllegalArgumentException("Nenhum cliente encontrado com o código '" + limpo + "'.");
        }
        if (encontrado.isVinculadoAEmpresa(empresaId)) {
            throw new IllegalArgumentException(encontrado.getNome() + " já está na lista desta empresa.");
        }
        encontrado.vincularEmpresa(empresaId);
        persistencia.salvarClientes(clientes);
        return encontrado;
    }

    public void desvincularClienteDaEmpresa(String empresaId, String clienteId) {
        buscarClientePorId(clienteId).ifPresent(cli -> {
            cli.desvincularEmpresa(empresaId);
            persistencia.salvarClientes(clientes);
        });
    }

    public Entregador vincularEntregadorPorCodigo(String empresaId, String codigoEntregador) {
        if (codigoEntregador == null || codigoEntregador.isBlank()) {
            throw new IllegalArgumentException("Digite o código do entregador (ex: ENT-3030).");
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
            throw new IllegalArgumentException("Nenhum entregador encontrado com o código '" + limpo + "'.");
        }
        if (encontrado.isVinculadoAEmpresa(empresaId)) {
            throw new IllegalArgumentException(encontrado.getNome() + " já está na frota desta empresa.");
        }
        encontrado.vincularEmpresa(empresaId);
        persistencia.salvarEntregadores(entregadores);
        return encontrado;
    }

    public void desvincularEntregadorDaEmpresa(String empresaId, String entregadorId) {
        buscarEntregadorPorId(entregadorId).ifPresent(ent -> {
            ent.desvincularEmpresa(empresaId);
            persistencia.salvarEntregadores(entregadores);
        });
    }

    public void atualizarDisponibilidadeEntregador(String entregadorId, boolean disponivel) {
        Entregador entregador = buscarEntregadorPorId(entregadorId)
                .orElseThrow(() -> new IllegalArgumentException("Entregador não encontrado: " + entregadorId));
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

    private void validarLoginDisponivel(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("O login é obrigatório.");
        }
        if (loginJaExiste(login)) {
            throw new IllegalArgumentException("O login '" + login.trim() + "' já está sendo usado.");
        }
    }

    public List<Usuario> listarTodosUsuarios() {
        List<Usuario> todos = new ArrayList<>();
        todos.addAll(empresas);
        todos.addAll(entregadores);
        todos.addAll(clientes);
        return Collections.unmodifiableList(todos);
    }

    public List<Empresa> listarEmpresas() {
        return Collections.unmodifiableList(empresas);
    }

    public List<Cliente> listarClientes() {
        return Collections.unmodifiableList(clientes);
    }

    public List<Cliente> listarClientesDaEmpresa(String empresaId) {
        List<Cliente> lista = new ArrayList<>();
        for (Cliente c : clientes) {
            if (c.isVinculadoAEmpresa(empresaId)) {
                lista.add(c);
            }
        }
        return lista;
    }

    public List<Entregador> listarEntregadores() {
        return Collections.unmodifiableList(entregadores);
    }

    public List<Entregador> listarEntregadoresDaEmpresa(String empresaId) {
        List<Entregador> lista = new ArrayList<>();
        for (Entregador e : entregadores) {
            if (e.isVinculadoAEmpresa(empresaId)) {
                lista.add(e);
            }
        }
        return lista;
    }

    public Optional<Empresa> buscarEmpresaPorId(String id) {
        for (Empresa e : empresas) {
            if (e.getId().equals(id)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    public Optional<Cliente> buscarClientePorId(String id) {
        for (Cliente c : clientes) {
            if (c.getId().equals(id)) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }

    public Optional<Entregador> buscarEntregadorPorId(String id) {
        for (Entregador e : entregadores) {
            if (e.getId().equals(id)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    public Map<String, Cliente> getMapaClientesPorId() {
        Map<String, Cliente> mapa = new LinkedHashMap<>();
        for (Cliente c : clientes) {
            mapa.put(c.getId(), c);
        }
        return mapa;
    }

    public void carregarCenarioDemo(EncomendaService encomendaService) {
        if (encomendaService == null) {
            throw new IllegalArgumentException("EncomendaService obrigatório.");
        }

        empresas.clear();
        entregadores.clear();
        clientes.clear();

        // 2 Empresas: Papelaria Vitória (Centro) e Papelaria Kalunga (Shopping Boulevard)
        Empresa papelariaVitoria = new Empresa(
                "emp-1",
                "Papelaria Vitória",
                "vitoria",
                "123",
                "14.328.910/0001-45",
                MapaConquistaData.buscarPorIdObrigatorio(1));

        Empresa papelariaKalunga = new Empresa(
                "emp-2",
                "Papelaria Kalunga",
                "kalunga",
                "123",
                "43.283.811/0050-12",
                MapaConquistaData.buscarPorIdObrigatorio(3));

        empresas.add(papelariaVitoria);
        empresas.add(papelariaKalunga);

        // 5 Entregadores: 2 da Vitória, 2 da Kalunga e 1 autônomo (trabalha por fora)
        entregadores.add(new Entregador("ent-1", "Lucas Motoboy", "lucas", "123",
                TipoVeiculo.MOTO, 35.0, 6, true, "#2563EB", "ENT-1010", List.of("emp-1")));
        entregadores.add(new Entregador("ent-2", "Carla Express", "carla", "123",
                TipoVeiculo.MOTO, 42.0, 6, true, "#15803D", "ENT-2020", List.of("emp-1")));

        entregadores.add(new Entregador("ent-3", "Pedro Entregas", "pedro", "123",
                TipoVeiculo.CARRO, 11.5, 10, true, "#7E22CE", "ENT-3030", List.of("emp-2")));
        entregadores.add(new Entregador("ent-4", "Mariana Duas Rodas", "mariana", "123",
                TipoVeiculo.MOTO, 38.0, 10, true, "#EA580C", "ENT-4040", List.of("emp-2")));

        entregadores.add(new Entregador("ent-5", "Rafael Autônomo", "rafael", "123",
                TipoVeiculo.CARRO, 10.5, 10, true, "#DC2626", "ENT-5050", new ArrayList<>()));

        // 4 clientes somente na Papelaria Kalunga
        clientes.add(new Cliente("cli-1", "Ana Paula Silva", "ana", "123", "(77) 99911-1001",
                MapaConquistaData.buscarPorIdObrigatorio(5), "CL-1001", List.of("emp-2")));
        clientes.add(new Cliente("cli-2", "Bruno Oliveira", "bruno", "123", "(77) 99911-1002",
                MapaConquistaData.buscarPorIdObrigatorio(4), "CL-1002", List.of("emp-2")));
        clientes.add(new Cliente("cli-3", "Camila Santos", "camila", "123", "(77) 99911-1003",
                MapaConquistaData.buscarPorIdObrigatorio(13), "CL-1003", List.of("emp-2")));
        clientes.add(new Cliente("cli-4", "Diego Ferreira", "diego", "123", "(77) 99911-1004",
                MapaConquistaData.buscarPorIdObrigatorio(14), "CL-1004", List.of("emp-2")));

        // 2 clientes somente na Papelaria Vitória
        clientes.add(new Cliente("cli-5", "Eduarda Costa", "eduarda", "123", "(77) 99911-1005",
                MapaConquistaData.buscarPorIdObrigatorio(16), "CL-1005", List.of("emp-1")));
        clientes.add(new Cliente("cli-6", "Felipe Almeida", "felipe", "123", "(77) 99911-1006",
                MapaConquistaData.buscarPorIdObrigatorio(19), "CL-1006", List.of("emp-1")));

        // 2 clientes agregados nas duas papelarias (Vitória e Kalunga)
        clientes.add(new Cliente("cli-7", "Gabriela Rocha", "gabriela", "123", "(77) 99911-1007",
                MapaConquistaData.buscarPorIdObrigatorio(6), "CL-1007", List.of("emp-1", "emp-2")));
        clientes.add(new Cliente("cli-8", "Henrique Lima", "henrique", "123", "(77) 99911-1008",
                MapaConquistaData.buscarPorIdObrigatorio(11), "CL-1008", List.of("emp-1", "emp-2")));

        // 4 clientes sem vínculo com nenhuma papelaria (para adicionar pelo código CL-XXXX)
        clientes.add(new Cliente("cli-9", "Isabela Souza", "isabela", "123", "(77) 99911-1009",
                MapaConquistaData.buscarPorIdObrigatorio(2), "CL-1009", new ArrayList<>()));
        clientes.add(new Cliente("cli-10", "João Pedro Nunes", "joao", "123", "(77) 99911-1010",
                MapaConquistaData.buscarPorIdObrigatorio(23), "CL-1010", new ArrayList<>()));
        clientes.add(new Cliente("cli-11", "Karina Ribeiro", "karina", "123", "(77) 99911-1011",
                MapaConquistaData.buscarPorIdObrigatorio(12), "CL-1011", new ArrayList<>()));
        clientes.add(new Cliente("cli-12", "Leonardo Teixeira", "leonardo", "123", "(77) 99911-1012",
                MapaConquistaData.buscarPorIdObrigatorio(20), "CL-1012", new ArrayList<>()));

        List<Encomenda> encomendasDemo = new ArrayList<>();
        // Pedidos da Papelaria Vitória (inclui pedidos de cli-7 e cli-8)
        encomendasDemo.add(new Encomenda("enc-1", "Caixa Lápis de Cor 36 Cores", "RC-1001", "emp-1", "cli-5", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-2", "Kit Desenho Técnico e Régua", "RC-1002", "emp-1", "cli-6", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-3", "Agenda Executiva Capa Dura", "RC-1003", "emp-1", "cli-7", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-4", "Quadro Branco Portátil", "RC-1004", "emp-1", "cli-8", null, StatusEntrega.CONFIRMADA, false));
        encomendasDemo.add(new Encomenda("enc-5", "Envelope Pardo Kraft A4", "RC-1005", "emp-1", "cli-5", null, StatusEntrega.AGUARDANDO_CONFIRMACAO, false));

        // Pedidos da Papelaria Kalunga (inclui pedidos dos mesmos cli-7 e cli-8)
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
