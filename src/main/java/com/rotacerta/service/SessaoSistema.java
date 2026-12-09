package com.rotacerta.service;

import com.rotacerta.model.Cliente;
import com.rotacerta.model.Empresa;
import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.PessoaAutorizada;
import com.rotacerta.model.StatusPedido;
import com.rotacerta.model.Usuario;

import java.time.LocalDate;
import java.util.ArrayList;

public class SessaoSistema {
    private static SessaoSistema instancia;
    private ControleUsuario controleUsuario;
    private ControlePedido controlePedido;
    private Usuario usuarioLogado;

    private SessaoSistema() {
        controleUsuario = new ControleUsuario();
        controlePedido = new ControlePedido();
        if (!controleUsuario.existeBaseSalva() || controleUsuario.listarTodos().isEmpty()) {
            restaurarDemonstracao();
        }
    }

    public static SessaoSistema getInstance() {
        if (instancia == null) {
            instancia = new SessaoSistema();
        }
        return instancia;
    }

    public ControleUsuario getControleUsuario() { return controleUsuario; }
    public ControlePedido getControlePedido() { return controlePedido; }
    public Usuario getUsuarioLogado() { return usuarioLogado; }
    public void setUsuarioLogado(Usuario usuario) { this.usuarioLogado = usuario; }
    public void encerrarSessao() { this.usuarioLogado = null; }

    public void restaurarDemonstracao() {
        ArrayList<Usuario> usuarios = new ArrayList<>();

        Empresa vitoria = new Empresa("EMP-1", "Papelaria Vitória", "12.345.678/0001-10",
                "(77) 3424-1100", "vitoria@rotacerta.com", "123", "Praça Barão do Rio Branco, 85 - Centro");
        Empresa kalunga = new Empresa("EMP-2", "Papelaria Kalunga", "98.765.432/0001-55",
                "(77) 3424-2200", "kalunga@rotacerta.com", "123", "Av. Olívia Flores, 2500 - Shopping Boulevard");

        Entregador lucas = new Entregador("ENT-1", "Lucas Oliveira", "111.222.333-44",
                "(77) 98811-1001", "lucas@rotacerta.com", "123", "Moto CG 160", true, 3);
        Entregador carla = new Entregador("ENT-2", "Carla Menezes", "222.333.444-55",
                "(77) 98822-2002", "carla@rotacerta.com", "123", "Fiorino Baú", true, 4);
        Entregador pedro = new Entregador("ENT-3", "Pedro Santana", "333.444.555-66",
                "(77) 98833-3003", "pedro@rotacerta.com", "123", "Moto Factor", true, 2);

        Cliente ana = new Cliente("CLI-1", "Ana Paula Souza", "444.555.666-77",
                "(77) 99101-1111", "ana@email.com", "123", "Av. Olívia Flores, 1240 - Candeias");
        ana.adicionarPessoaAutorizada(new PessoaAutorizada("AUT-1", "Marcos Souza", "Cônjuge", "555.111.222-33", "(77) 99101-9999"));
        ana.adicionarPessoaAutorizada(new PessoaAutorizada("AUT-2", "José Carlos", "Porteiro", "RG 09452118", "(77) 3421-4400"));

        Cliente bruno = new Cliente("CLI-2", "Bruno Ferreira", "555.666.777-88",
                "(77) 99102-2222", "bruno@email.com", "123", "Rua Siqueira Campos, 410 - Recreio");
        Cliente camila = new Cliente("CLI-3", "Camila Rocha", "666.777.888-99",
                "(77) 99103-3333", "camila@email.com", "123", "Av. Juracy Magalhães, 880 - Boa Vista");
        Cliente diego = new Cliente("CLI-4", "Diego Almeida", "777.888.999-00",
                "(77) 99104-4444", "diego@email.com", "123", "Av. Brumado, 1520 - Brasil");

        vitoria.vincularCliente(ana.getId());
        vitoria.vincularCliente(bruno.getId());
        vitoria.vincularCliente(camila.getId());
        vitoria.vincularCliente(diego.getId());
        vitoria.vincularEntregador(lucas.getId());
        vitoria.vincularEntregador(carla.getId());
        vitoria.vincularEntregador(pedro.getId());

        kalunga.vincularCliente(diego.getId());
        kalunga.vincularEntregador(pedro.getId());

        usuarios.add(vitoria);
        usuarios.add(kalunga);
        usuarios.add(lucas);
        usuarios.add(carla);
        usuarios.add(pedro);
        usuarios.add(ana);
        usuarios.add(bruno);
        usuarios.add(camila);
        usuarios.add(diego);
        controleUsuario.substituirTodos(usuarios);

        LocalDate hoje = LocalDate.now();
        ArrayList<Pedido> pedidos = new ArrayList<>();

        Pedido pedido1 = new Pedido("PED-1", "Kit Escolar Completo", "RC-4821", vitoria.getId(), ana.getId(),
                lucas.getId(), ana.getEndereco(), hoje, hoje, "14:00 - 18:00", StatusPedido.AGUARDANDO_CONFIRMACAO);
        pedido1.registrarHistorico("Pedido cadastrado por Papelaria Vitória.");

        Pedido pedido2 = new Pedido("PED-2", "2 Caixas de Papel A4", "RC-7392", vitoria.getId(), ana.getId(),
                lucas.getId(), ana.getEndereco(), hoje.minusDays(1), hoje, "08:00 - 12:00", StatusPedido.EM_ROTA);
        pedido2.setEntregadorAceitou(true);
        pedido2.registrarHistorico("Cliente confirmou presença. Entregador aceitou e saiu para entrega.");

        Pedido pedido3 = new Pedido("PED-3", "Impressora Multifuncional", "RC-5190", vitoria.getId(), bruno.getId(),
                carla.getId(), bruno.getEndereco(), hoje.minusDays(1), hoje, "14:00 - 18:00", StatusPedido.REAGENDAMENTO_SOLICITADO);
        pedido3.setDataSugerida(hoje.plusDays(1));
        pedido3.setHorarioSugerido("18:00 - 20:00");
        pedido3.setMotivoReagendamento("Estarei no trabalho ou aula");
        pedido3.registrarHistorico("Cliente solicitou reagendamento para amanhã (18:00 - 20:00).");

        Pedido pedido4 = new Pedido("PED-4", "Cadernos Universitários", "RC-6104", vitoria.getId(), camila.getId(),
                lucas.getId(), camila.getEndereco(), hoje.minusDays(1), hoje, "14:00 - 18:00", StatusPedido.CONFIRMADO);
        pedido4.registrarHistorico("Cliente confirmou disponibilidade.");

        Pedido pedido5 = new Pedido("PED-5", "Mesa Digitalizadora", "RC-2045", vitoria.getId(), ana.getId(),
                lucas.getId(), ana.getEndereco(), hoje.minusDays(4), hoje.minusDays(3), "08:00 - 12:00", StatusPedido.ENTREGUE);
        pedido5.setRecebidoPor("Marcos Souza (Cônjuge)");
        pedido5.registrarHistorico("Entregue com código validado para Marcos Souza.");

        Pedido pedido6 = new Pedido("PED-6", "Cadeira de Escritório", "RC-3318", vitoria.getId(), bruno.getId(),
                carla.getId(), bruno.getEndereco(), hoje.minusDays(5), hoje.minusDays(4), "18:00 - 20:00", StatusPedido.ENTREGUE);
        pedido6.setFoiReagendado(true);
        pedido6.setRecebidoPor("Bruno Ferreira");
        pedido6.registrarHistorico("Reagendado e entregue com código validado.");

        Pedido pedido7 = new Pedido("PED-7", "Toner Laser Preto", "RC-8820", vitoria.getId(), diego.getId(),
                pedro.getId(), diego.getEndereco(), hoje.minusDays(3), hoje.minusDays(2), "08:00 - 12:00", StatusPedido.NAO_REALIZADO);
        pedido7.adicionarMotivoInsucesso("Destinatário ausente");
        pedido7.registrarHistorico("Tentativa malsucedida: Destinatário ausente.");

        Pedido pedido8 = new Pedido("PED-8", "Kit Escritório Kalunga", "RC-1579", kalunga.getId(), diego.getId(),
                pedro.getId(), diego.getEndereco(), hoje.minusDays(2), hoje.minusDays(1), "14:00 - 18:00", StatusPedido.ENTREGUE);
        pedido8.setRecebidoPor("Diego Almeida");
        pedido8.registrarHistorico("Entregue com código validado.");

        pedidos.add(pedido1);
        pedidos.add(pedido2);
        pedidos.add(pedido3);
        pedidos.add(pedido4);
        pedidos.add(pedido5);
        pedidos.add(pedido6);
        pedidos.add(pedido7);
        pedidos.add(pedido8);
        controlePedido.substituirTodos(pedidos);
    }
}
