package com.rotacerta.controller;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PerfilUsuario;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.RepositorioUsuario;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.model.Usuario;

import java.time.LocalDate;
import java.util.ArrayList;

// Controla login, cadastro, recuperacao de senha, pessoas autorizadas e carga de demonstracao
public class ControleUsuario {
    private RepositorioUsuario repositorio;
    private ArrayList<Usuario> listaUsuarios;
    private int contadorUsuario = 1;
    private int contadorAutorizado = 1;

    public ControleUsuario() {
        this(new RepositorioUsuario());
    }

    public ControleUsuario(RepositorioUsuario repositorio) {
        this.repositorio = repositorio;
        this.listaUsuarios = repositorio.listarTodos();
        atualizarContadores();
    }

    public boolean existeBaseSalva() {
        return repositorio.existeBaseSalva();
    }

    private void atualizarContadores() {
        int maiorU = 0;
        int maiorP = 0;
        for (Usuario u : listaUsuarios) {
            int n = extrairNumeroId(u.getId());
            if (n > maiorU) maiorU = n;

            if (u instanceof Cliente) {
                for (PessoaAutorizada pa : ((Cliente) u).getPessoasAutorizadas()) {
                    int np = extrairNumeroId(pa.getId());
                    if (np > maiorP) maiorP = np;
                }
            }
        }
        contadorUsuario = maiorU + 1;
        contadorAutorizado = maiorP + 1;
    }

    private int extrairNumeroId(String id) {
        if (id == null) return 0;
        int traco = id.lastIndexOf('-');
        if (traco < 0 || traco + 1 >= id.length()) return 0;
        try {
            return Integer.parseInt(id.substring(traco + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String gerarIdUsuario(PerfilUsuario perfil) {
        String prefixo = "USR-";
        if (perfil == PerfilUsuario.EMPRESA) {
            prefixo = "EMP-";
        } else if (perfil == PerfilUsuario.ENTREGADOR) {
            prefixo = "ENT-";
        } else {
            prefixo = "CLI-";
        }
        String id = prefixo + contadorUsuario;
        contadorUsuario++;
        return id;
    }

    private String gerarIdAutorizado() {
        String id = "AUT-" + contadorAutorizado;
        contadorAutorizado++;
        return id;
    }

    public void salvar() {
        repositorio.salvarTodos(listaUsuarios);
    }

    // Autenticacao por e-mail e senha com excecoes proprias
    public Usuario login(String email, String senha)
            throws UsuarioNaoEncontradoException, SenhaIncorretaException {
        if (email == null || email.isBlank()) {
            throw new UsuarioNaoEncontradoException("Informe o e-mail para entrar.");
        }
        String limpo = email.trim();
        for (Usuario u : listaUsuarios) {
            if (u.getEmail().equalsIgnoreCase(limpo)) {
                if (u.getSenha().equals(senha)) {
                    return u;
                }
                throw new SenhaIncorretaException("Senha incorreta para o e-mail informado.");
            }
        }
        throw new UsuarioNaoEncontradoException("Nenhuma conta encontrada com o e-mail: " + limpo);
    }

    // Recuperacao de senha confirmando e-mail + CPF/CNPJ cadastrado
    public void recuperarSenha(String email, String documento, String novaSenha)
            throws UsuarioNaoEncontradoException {
        if (email == null || email.isBlank()) {
            throw new UsuarioNaoEncontradoException("Informe o e-mail da conta.");
        }
        if (novaSenha == null || novaSenha.isBlank()) {
            throw new IllegalArgumentException("Informe a nova senha.");
        }
        String emailLimpo = email.trim();
        String docInformado = somenteDigitos(documento);

        for (Usuario u : listaUsuarios) {
            if (u.getEmail().equalsIgnoreCase(emailLimpo)) {
                String docSalvo = somenteDigitos(u.getDocumento());
                if (!docSalvo.isBlank() && !docSalvo.equals(docInformado)) {
                    throw new IllegalArgumentException("CPF/CNPJ nao confere com o cadastro desta conta.");
                }
                u.setSenha(novaSenha.trim());
                salvar();
                return;
            }
        }
        throw new UsuarioNaoEncontradoException("Conta nao encontrada para o e-mail: " + emailLimpo);
    }

    private String somenteDigitos(String texto) {
        if (texto == null) return "";
        return texto.replaceAll("[^0-9]", "");
    }

    // Cadastro de novo usuario para qualquer um dos 3 perfis
    public Usuario cadastrarUsuario(PerfilUsuario perfil, String nome, String documento,
                                    String telefone, String email, String senha,
                                    String enderecoOuVeiculo) throws CadastroDuplicadoException {
        if (perfil == null) {
            throw new IllegalArgumentException("Selecione o tipo de conta.");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Informe o nome ou razao social.");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Informe um e-mail valido.");
        }
        if (senha == null || senha.isBlank()) {
            throw new IllegalArgumentException("Informe uma senha.");
        }

        String emailLimpo = email.trim().toLowerCase();
        for (Usuario u : listaUsuarios) {
            if (u.getEmail().equalsIgnoreCase(emailLimpo)) {
                throw new CadastroDuplicadoException("Ja existe uma conta cadastrada com o e-mail: " + emailLimpo);
            }
        }

        String id = gerarIdUsuario(perfil);
        Usuario novo;
        if (perfil == PerfilUsuario.USUARIO) {
            novo = new Cliente(id, nome, documento, telefone, emailLimpo, senha, enderecoOuVeiculo);
        } else if (perfil == PerfilUsuario.EMPRESA) {
            novo = new Empresa(id, nome, documento, telefone, emailLimpo, senha, enderecoOuVeiculo);
        } else {
            String veiculo = (enderecoOuVeiculo == null || enderecoOuVeiculo.isBlank()) ? "Moto" : enderecoOuVeiculo;
            novo = new Entregador(id, nome, documento, telefone, emailLimpo, senha, veiculo, true);
        }

        listaUsuarios.add(novo);
        salvar();
        return novo;
    }

    public void removerUsuario(String usuarioId) {
        for (int i = 0; i < listaUsuarios.size(); i++) {
            if (listaUsuarios.get(i).getId().equals(usuarioId)) {
                listaUsuarios.remove(i);
                salvar();
                return;
            }
        }
    }

    public void alternarDisponibilidadeEntregador(String entregadorId, boolean disponivel) {
        Entregador ent = buscarEntregadorPorId(entregadorId);
        if (ent != null) {
            ent.setDisponivel(disponivel);
            salvar();
        }
    }

    // CRUD de Pessoas Autorizadas a receber encomendas pelo cliente
    public PessoaAutorizada adicionarPessoaAutorizada(String clienteId, String nome,
                                                      String parentesco, String documento, String telefone) {
        Cliente cliente = buscarClientePorId(clienteId);
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente nao encontrado.");
        }
        PessoaAutorizada nova = new PessoaAutorizada(gerarIdAutorizado(), nome, parentesco, documento, telefone);
        cliente.adicionarPessoaAutorizada(nova);
        salvar();
        return nova;
    }

    public void editarPessoaAutorizada(String clienteId, String pessoaId, String nome,
                                       String parentesco, String documento, String telefone) {
        Cliente cliente = buscarClientePorId(clienteId);
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente nao encontrado.");
        }
        for (PessoaAutorizada pa : cliente.getPessoasAutorizadas()) {
            if (pa.getId().equals(pessoaId)) {
                if (nome == null || nome.isBlank()) {
                    throw new IllegalArgumentException("Nome da pessoa autorizada e obrigatorio.");
                }
                pa.setNome(nome);
                pa.setParentesco(parentesco);
                pa.setDocumento(documento);
                pa.setTelefone(telefone);
                salvar();
                return;
            }
        }
        throw new IllegalArgumentException("Pessoa autorizada nao encontrada.");
    }

    public void removerPessoaAutorizada(String clienteId, String pessoaId) {
        Cliente cliente = buscarClientePorId(clienteId);
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente nao encontrado.");
        }
        cliente.removerPessoaAutorizada(pessoaId);
        salvar();
    }

    public ArrayList<Usuario> listarTodos() {
        return new ArrayList<>(listaUsuarios);
    }

    public ArrayList<Cliente> listarClientes() {
        ArrayList<Cliente> resultado = new ArrayList<>();
        for (Usuario u : listaUsuarios) {
            if (u instanceof Cliente) {
                resultado.add((Cliente) u);
            }
        }
        return resultado;
    }

    public ArrayList<Empresa> listarEmpresas() {
        ArrayList<Empresa> resultado = new ArrayList<>();
        for (Usuario u : listaUsuarios) {
            if (u instanceof Empresa) {
                resultado.add((Empresa) u);
            }
        }
        return resultado;
    }

    public ArrayList<Entregador> listarEntregadores() {
        ArrayList<Entregador> resultado = new ArrayList<>();
        for (Usuario u : listaUsuarios) {
            if (u instanceof Entregador) {
                resultado.add((Entregador) u);
            }
        }
        return resultado;
    }

    public Usuario buscarPorId(String id) {
        if (id == null) return null;
        for (Usuario u : listaUsuarios) {
            if (u.getId().equals(id)) {
                return u;
            }
        }
        return null;
    }

    public Cliente buscarClientePorId(String id) {
        Usuario u = buscarPorId(id);
        return (u instanceof Cliente) ? (Cliente) u : null;
    }

    public Empresa buscarEmpresaPorId(String id) {
        Usuario u = buscarPorId(id);
        return (u instanceof Empresa) ? (Empresa) u : null;
    }

    public Entregador buscarEntregadorPorId(String id) {
        Usuario u = buscarPorId(id);
        return (u instanceof Entregador) ? (Entregador) u : null;
    }

    public String buscarNomePorId(String id) {
        Usuario u = buscarPorId(id);
        return u == null ? "Nao atribuido" : u.getNome();
    }

    // Carrega cenario de demonstracao de Vitoria da Conquista - BA com todos os fluxos prontos
    public void carregarDadosDemonstracao(ControlePedido controlePedido) {
        listaUsuarios.clear();

        // 2 Empresas locais
        Empresa vitoria = new Empresa("EMP-1", "Papelaria Vitória", "12.345.678/0001-10",
                "(77) 3424-1100", "vitoria@rotacerta.com", "123", "Praça Barão do Rio Branco, 85 - Centro");
        Empresa kalunga = new Empresa("EMP-2", "Papelaria Kalunga", "98.765.432/0001-55",
                "(77) 3424-2200", "kalunga@rotacerta.com", "123", "Av. Olívia Flores, 2500 - Shopping Boulevard");

        // 3 Entregadores
        Entregador lucas = new Entregador("ENT-1", "Lucas Oliveira", "111.222.333-44",
                "(77) 98811-1001", "lucas@rotacerta.com", "123", "Moto Honda CG 160", true);
        Entregador carla = new Entregador("ENT-2", "Carla Menezes", "222.333.444-55",
                "(77) 98822-2002", "carla@rotacerta.com", "123", "Fiorino Baú", true);
        Entregador pedro = new Entregador("ENT-3", "Pedro Santana", "333.444.555-66",
                "(77) 98833-3003", "pedro@rotacerta.com", "123", "Moto Yamaha Factor", true);

        // 4 Clientes (Usuarios)
        Cliente ana = new Cliente("CLI-1", "Ana Paula Souza", "444.555.666-77",
                "(77) 99101-1111", "ana@email.com", "123", "Av. Olívia Flores, 1240, Apt 302 - Candeias");
        ana.adicionarPessoaAutorizada(new PessoaAutorizada("AUT-1", "Marcos Souza", "Cônjuge", "555.111.222-33", "(77) 99101-9999"));
        ana.adicionarPessoaAutorizada(new PessoaAutorizada("AUT-2", "Sr. José Carlos", "Porteiro", "RG 09.452.118-BA", "(77) 3421-4400"));

        Cliente bruno = new Cliente("CLI-2", "Bruno Ferreira", "555.666.777-88",
                "(77) 99102-2222", "bruno@email.com", "123", "Rua Siqueira Campos, 410 - Recreio");
        bruno.adicionarPessoaAutorizada(new PessoaAutorizada("AUT-3", "Luciana Ferreira", "Irmã", "666.222.333-44", "(77) 99102-8888"));

        Cliente camila = new Cliente("CLI-3", "Camila Rocha", "666.777.888-99",
                "(77) 99103-3333", "camila@email.com", "123", "Av. Juracy Magalhães, 880 - Boa Vista");

        Cliente diego = new Cliente("CLI-4", "Diego Almeida", "777.888.999-00",
                "(77) 99104-4444", "diego@email.com", "123", "Av. Brumado, 1520 - Brasil");
        diego.adicionarPessoaAutorizada(new PessoaAutorizada("AUT-4", "Fernanda Lima", "Vizinha", "888.333.444-55", "(77) 99104-7777"));

        listaUsuarios.add(vitoria);
        listaUsuarios.add(kalunga);
        listaUsuarios.add(lucas);
        listaUsuarios.add(carla);
        listaUsuarios.add(pedro);
        listaUsuarios.add(ana);
        listaUsuarios.add(bruno);
        listaUsuarios.add(camila);
        listaUsuarios.add(diego);

        atualizarContadores();
        salvar();

        if (controlePedido == null) {
            return;
        }

        LocalDate hoje = LocalDate.now();
        ArrayList<Pedido> pedidosDemo = new ArrayList<>();

        // Pedido 1: Aguardando confirmacao da Ana (para demonstrar confirmacao na hora)
        Pedido p1 = new Pedido("PED-1", "Kit Escolar Completo + Mochila", "RC-4821",
                vitoria.getId(), ana.getId(), lucas.getId(), ana.getEndereco(),
                hoje, hoje, "14:00 - 18:00", StatusPedido.AGUARDANDO_CONFIRMACAO);
        p1.registrarHistorico("Pedido cadastrado por Papelaria Vitória com codigo RC-4821.");
        pedidosDemo.add(p1);

        // Pedido 2: Confirmado e em rota com Lucas (pronto para validar codigo na tela do entregador)
        Pedido p2 = new Pedido("PED-2", "2 Caixas de Papel A4 + Cartuchos", "RC-7392",
                vitoria.getId(), ana.getId(), lucas.getId(), ana.getEndereco(),
                hoje.minusDays(1), hoje, "08:00 - 12:00", StatusPedido.EM_ROTA);
        p2.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");
        p2.registrarHistorico("Cliente confirmou disponibilidade.");
        p2.registrarHistorico("Pedido liberado pela empresa para tentativa de entrega.");
        pedidosDemo.add(p2);

        // Pedido 3: Reagendamento solicitado por Bruno (para empresa aprovar na demonstracao)
        Pedido p3 = new Pedido("PED-3", "Impressora Multifuncional Wi-Fi", "RC-5190",
                vitoria.getId(), bruno.getId(), carla.getId(), bruno.getEndereco(),
                hoje.minusDays(1), hoje, "14:00 - 18:00", StatusPedido.REAGENDAMENTO_SOLICITADO);
        p3.setDataSugerida(hoje.plusDays(1));
        p3.setHorarioSugerido("18:00 - 20:00");
        p3.setMotivoReagendamento("Estarei em aula na UESB à tarde.");
        p3.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");
        p3.registrarHistorico("Cliente solicitou reagendamento para " + p3.getSugestaoReagendamentoResumo() + ".");
        pedidosDemo.add(p3);

        // Pedido 4: Confirmado por Camila (pronto para envio ou entrega)
        Pedido p4 = new Pedido("PED-4", "Cadernos Universitários (10 un.)", "RC-6104",
                vitoria.getId(), camila.getId(), lucas.getId(), camila.getEndereco(),
                hoje.minusDays(1), hoje, "14:00 - 18:00", StatusPedido.CONFIRMADO);
        p4.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");
        p4.registrarHistorico("Cliente confirmou disponibilidade para hoje.");
        pedidosDemo.add(p4);

        // Pedido 5: Entregue com sucesso (alimenta indicadores e historico)
        Pedido p5 = new Pedido("PED-5", "Mesa Digitalizadora + Canetas", "RC-2045",
                vitoria.getId(), ana.getId(), lucas.getId(), ana.getEndereco(),
                hoje.minusDays(4), hoje.minusDays(3), "08:00 - 12:00", StatusPedido.ENTREGUE);
        p5.setRecebidoPor("Marcos Souza (Cônjuge)");
        p5.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");
        p5.registrarHistorico("Cliente confirmou disponibilidade.");
        p5.registrarHistorico("Entrega concluida por Lucas Oliveira com codigo RC-2045. Recebido por: Marcos Souza.");
        pedidosDemo.add(p5);

        // Pedido 6: Entregue apos reagendamento (alimenta indicadores de reagendados + sucesso)
        Pedido p6 = new Pedido("PED-6", "Cadeira de Escritório Ergonômica", "RC-3318",
                vitoria.getId(), bruno.getId(), carla.getId(), bruno.getEndereco(),
                hoje.minusDays(6), hoje.minusDays(4), "18:00 - 20:00", StatusPedido.ENTREGUE);
        p6.setFoiReagendado(true);
        p6.setRecebidoPor("Bruno Ferreira");
        p6.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");
        p6.registrarHistorico("Empresa aprovou reagendamento para horario noturno.");
        p6.registrarHistorico("Entrega concluida por Carla Menezes com codigo RC-3318.");
        pedidosDemo.add(p6);

        // Pedido 7: Tentativa malsucedida (Destinatario ausente)
        Pedido p7 = new Pedido("PED-7", "Toner Laser Preto Original", "RC-8820",
                vitoria.getId(), diego.getId(), pedro.getId(), diego.getEndereco(),
                hoje.minusDays(3), hoje.minusDays(2), "08:00 - 12:00", StatusPedido.NAO_REALIZADO);
        p7.adicionarMotivoInsucesso("Destinatário ausente");
        p7.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");
        p7.registrarHistorico("Tentativa malsucedida registrada por Pedro Santana. Motivo: Destinatário ausente.");
        pedidosDemo.add(p7);

        // Pedido 8: Tentativa malsucedida (Endereco incorreto)
        Pedido p8 = new Pedido("PED-8", "Quadro Branco Magnético 120x90", "RC-9142",
                vitoria.getId(), camila.getId(), carla.getId(), camila.getEndereco(),
                hoje.minusDays(9), hoje.minusDays(8), "14:00 - 18:00", StatusPedido.NAO_REALIZADO);
        p8.adicionarMotivoInsucesso("Endereço incorreto");
        p8.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");
        p8.registrarHistorico("Tentativa malsucedida registrada por Carla Menezes. Motivo: Endereço incorreto.");
        pedidosDemo.add(p8);

        // Pedido 9: Entregue pela Kalunga (segunda empresa para demonstracao)
        Pedido p9 = new Pedido("PED-9", "Kit Escritório Premium", "RC-1579",
                kalunga.getId(), diego.getId(), pedro.getId(), diego.getEndereco(),
                hoje.minusDays(2), hoje.minusDays(1), "14:00 - 18:00", StatusPedido.ENTREGUE);
        p9.setRecebidoPor("Fernanda Lima (Vizinha)");
        p9.registrarHistorico("Pedido cadastrado por Papelaria Kalunga.");
        p9.registrarHistorico("Entrega concluida por Pedro Santana com codigo RC-1579.");
        pedidosDemo.add(p9);

        // Pedido 10: Reagendado na Kalunga
        Pedido p10 = new Pedido("PED-10", "Fragmentadora de Papel 8 Folhas", "RC-6634",
                kalunga.getId(), bruno.getId(), lucas.getId(), bruno.getEndereco(),
                hoje.minusDays(2), hoje.plusDays(1), "08:00 - 12:00", StatusPedido.REAGENDADO);
        p10.setFoiReagendado(true);
        p10.registrarHistorico("Pedido cadastrado por Papelaria Kalunga.");
        p10.registrarHistorico("Empresa aprovou reagendamento.");
        pedidosDemo.add(p10);

        controlePedido.substituirTodos(pedidosDemo);
    }
}
