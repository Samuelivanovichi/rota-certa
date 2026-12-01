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
        return Collections.unmodifiableMap(mapa);
    }

    public void carregarCenarioDemo(EncomendaService encomendaService) {
        if (encomendaService == null) {
            throw new IllegalArgumentException("EncomendaService obrigatório.");
        }

        empresas.clear();
        entregadores.clear();
        clientes.clear();

        Empresa papelariaVitoria = new Empresa(
                "emp-1",
                "Papelaria Vitória",
                "papelaria",
                "123",
                "14.328.910/0001-45",
                MapaConquistaData.buscarPorIdObrigatorio(1));

        empresas.add(papelariaVitoria);

        // 3 entregadores cadastrados na Papelaria Vitória (capacidade total = 18)
        entregadores.add(new Entregador("ent-1", "Lucas Moto Express", "lucas", "123",
                TipoVeiculo.MOTO, 35.0, 6, true, "#2563EB", "ENT-1010", Set.of("emp-1")));
        entregadores.add(new Entregador("ent-2", "Carla Duas Rodas", "carla", "123",
                TipoVeiculo.MOTO, 42.0, 6, true, "#15803D", "ENT-2020", Set.of("emp-1")));
        entregadores.add(new Entregador("ent-3", "Pedro Carro Fiorino", "pedro", "123",
                TipoVeiculo.CARRO, 11.5, 6, true, "#7E22CE", "ENT-3030", Set.of("emp-1")));

        // 2 entregadores não cadastrados na loja (recebem entregas pelo Rota Certa)
        entregadores.add(new Entregador("ent-4", "Rafael Autônomo", "rafael", "123",
                TipoVeiculo.CARRO, 10.5, 5, true, "#EA580C", "ENT-4040", Set.of()));
        entregadores.add(new Entregador("ent-5", "Mariana Bike Express", "mariana", "123",
                TipoVeiculo.BICICLETA, 0.0, 4, true, "#DB2777", "ENT-5050", Set.of()));

        // Seleciona 25 endereços distintos espalhados pela cidade (sem repetir a base no Centro)
        List<PontoMapa> disponiveisMapa = new ArrayList<>();
        for (PontoMapa p : MapaConquistaData.getPontosOrdenados()) {
            if (p.getId() != 1) {
                disponiveisMapa.add(p);
            }
        }
        List<PontoMapa> pontosClientes = new ArrayList<>();
        int passo = Math.max(1, disponiveisMapa.size() / 25);
        for (int i = 0; i < 25; i++) {
            int idx = Math.min(disponiveisMapa.size() - 1, (i * disponiveisMapa.size()) / 25);
            PontoMapa candidato = disponiveisMapa.get(idx);
            while (pontosClientes.contains(candidato)) {
                idx = (idx + 1) % disponiveisMapa.size();
                candidato = disponiveisMapa.get(idx);
                if (passo == 0) break;
            }
            pontosClientes.add(candidato);
        }

        String[][] dadosClientes = {
                {"Ana Paula Silva", "ana", "(77) 99911-1001"},
                {"Bruno Oliveira", "bruno", "(77) 99911-1002"},
                {"Camila Santos", "camila", "(77) 99911-1003"},
                {"Diego Ferreira", "diego", "(77) 99911-1004"},
                {"Eduarda Costa", "eduarda", "(77) 99911-1005"},
                {"Felipe Almeida", "felipe", "(77) 99911-1006"},
                {"Gabriela Rocha", "gabriela", "(77) 99911-1007"},
                {"Henrique Lima", "henrique", "(77) 99911-1008"},
                {"Isabela Souza", "isabela", "(77) 99911-1009"},
                {"João Pedro Nunes", "joao", "(77) 99911-1010"},
                {"Karina Ribeiro", "karina", "(77) 99911-1011"},
                {"Leonardo Teixeira", "leonardo", "(77) 99911-1012"},
                {"Mariana Cardoso", "mcardoso", "(77) 99911-1013"},
                {"Natália Gomes", "natalia", "(77) 99911-1014"},
                {"Otávio Barbosa", "otavio", "(77) 99911-1015"},
                {"Patrícia Dias", "patricia", "(77) 99911-1016"},
                {"Rafael Mendes", "rmendes", "(77) 99911-1017"},
                {"Sabrina Araújo", "sabrina", "(77) 99911-1018"},
                {"Thiago Correia", "thiago", "(77) 99911-1019"},
                {"Úrsula Moreira", "ursula", "(77) 99911-1020"},
                {"Vinícius Andrade", "vinicius", "(77) 99911-1021"},
                {"Wesley Batista", "wesley", "(77) 99911-1022"},
                {"Yasmin Nogueira", "yasmin", "(77) 99911-1023"},
                {"Zeca Freitas", "zeca", "(77) 99911-1024"},
                {"Beatriz Castro", "beatriz", "(77) 99911-1025"}
        };

        String[] itensPapelaria = {
                "Kit Cadernos Universitários (10 unid.)",
                "Caixa Resma Papel Sulfite A4",
                "Kit Canetas Gel e Marca-Texto",
                "Mochila Escolar Reforçada",
                "Pasta Catálogo 100 Envelopes",
                "Agenda Executiva Capa Dura",
                "Kit Desenho Técnico e Régua",
                "Caixa Lápis de Cor 36 Cores",
                "Pacote Cartolina e Papel Cartão",
                "Calculadora Científica Escolar",
                "Estojo Organizador Duplo",
                "Bloco Fichário + Refil Pautado",
                "Tinta Guache e Pincéis Artísticos",
                "Envelope Pardo Kraft A4 (50 unid.)",
                "Quadro Branco Portátil + Pincéis",
                "Tesoura, Cola Bastão e Fita Adesiva",
                "Grampeador Metálico e Extrator",
                "Caderno de Caligrafia + Brochura",
                "Etiquetas Adesivas e Post-it",
                "Kit Geometria Compasso e Transferidor",
                "Toner e Papel Fotográfico Brilhante",
                "Plastificadora + Polaseal A4",
                "Livros Didáticos Ensino Médio",
                "Kit Escritório Organizador de Mesa",
                "Prancheta Acrílica e Caneta Permanente"
        };

        List<Encomenda> encomendasDemo = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            String cliId = "cli-" + (i + 1);
            String codVinculo = "CL-" + (1001 + i);
            clientes.add(new Cliente(
                    cliId,
                    dadosClientes[i][0],
                    dadosClientes[i][1],
                    "123",
                    dadosClientes[i][2],
                    pontosClientes.get(i),
                    codVinculo,
                    Set.of("emp-1")));

            String encId = "enc-" + (i + 1);
            String codEntrega = "RC-" + (1001 + i);

            StatusEntrega status;
            String entregadorAtribuido = null;
            if (i < 21) {
                status = StatusEntrega.CONFIRMADA;
            } else if (i < 23) {
                status = StatusEntrega.AGUARDANDO_CONFIRMACAO;
            } else {
                // 2 pedidos já entregues pelo Lucas (azul) para mostrar que Entregue tem cor distinta
                status = StatusEntrega.ENTREGUE;
                entregadorAtribuido = "ent-1";
            }

            encomendasDemo.add(new Encomenda(
                    encId,
                    itensPapelaria[i],
                    codEntrega,
                    "emp-1",
                    cliId,
                    entregadorAtribuido,
                    status,
                    false));
        }

        salvarTudo();
        encomendaService.substituirTodas(encomendasDemo);
    }
}
