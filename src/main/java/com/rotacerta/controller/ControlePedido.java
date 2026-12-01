package com.rotacerta.controller;

import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.RepositorioPedido;
import com.rotacerta.model.StatusPedido;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Controla o fluxo dos pedidos: cadastro, disponibilidade, reagendamento, validacao e indicadores
public class ControlePedido {
    private RepositorioPedido repositorio;
    private ArrayList<Pedido> listaPedidos;
    private int contadorId = 1;

    public ControlePedido() {
        this(new RepositorioPedido());
    }

    public ControlePedido(RepositorioPedido repositorio) {
        this.repositorio = repositorio;
        this.listaPedidos = repositorio.listarTodos();
        atualizarContadorId();
    }

    private void atualizarContadorId() {
        int maior = 0;
        for (Pedido p : listaPedidos) {
            String id = p.getId();
            if (id.startsWith("PED-")) {
                try {
                    int n = Integer.parseInt(id.substring(4));
                    if (n > maior) {
                        maior = n;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        contadorId = maior + 1;
    }

    private String gerarProximoId() {
        String id = "PED-" + contadorId;
        contadorId++;
        return id;
    }

    private String gerarCodigoUnico() {
        for (int tentativa = 0; tentativa < 50; tentativa++) {
            String codigo = Pedido.gerarCodigoConfirmacao();
            boolean repetido = false;
            for (Pedido p : listaPedidos) {
                if (p.getCodigoConfirmacao().equalsIgnoreCase(codigo)) {
                    repetido = true;
                    break;
                }
            }
            if (!repetido) {
                return codigo;
            }
        }
        return "RC-" + (1000 + listaPedidos.size());
    }

    public void salvar() {
        repositorio.salvarTodos(listaPedidos);
    }

    public void substituirTodos(ArrayList<Pedido> novosPedidos) {
        listaPedidos.clear();
        if (novosPedidos != null) {
            for (Pedido p : novosPedidos) {
                listaPedidos.add(p);
            }
        }
        atualizarContadorId();
        salvar();
    }

    public ArrayList<Pedido> listarTodos() {
        return new ArrayList<>(listaPedidos);
    }

    public Pedido buscarPorId(String id) {
        if (id == null) {
            return null;
        }
        for (Pedido p : listaPedidos) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    private Pedido exigirPedido(String pedidoId) {
        Pedido p = buscarPorId(pedidoId);
        if (p == null) {
            throw new PedidoInvalidoException("Pedido nao encontrado: " + pedidoId);
        }
        return p;
    }

    // Empresa cadastra novo pedido (status inicial: Aguardando confirmacao)
    public Pedido cadastrarPedido(String descricao, String empresaId, String clienteId,
                                  String entregadorId, String enderecoEntrega,
                                  LocalDate dataPrevista, String horarioPrevisto,
                                  String nomeEmpresa) {
        if (descricao == null || descricao.isBlank()) {
            throw new PedidoInvalidoException("Informe a descricao da encomenda.");
        }
        if (clienteId == null || clienteId.isBlank()) {
            throw new PedidoInvalidoException("Selecione o cliente destinatario.");
        }
        if (enderecoEntrega == null || enderecoEntrega.isBlank()) {
            throw new PedidoInvalidoException("Informe o endereco de entrega.");
        }
        if (dataPrevista == null) {
            throw new PedidoInvalidoException("Informe a data prevista para a entrega.");
        }
        if (horarioPrevisto == null || horarioPrevisto.isBlank()) {
            throw new PedidoInvalidoException("Informe a janela de horario prevista.");
        }

        String codigo = gerarCodigoUnico();
        Pedido novo = new Pedido(
                gerarProximoId(),
                descricao.trim(),
                codigo,
                empresaId,
                clienteId,
                entregadorId,
                enderecoEntrega.trim(),
                LocalDate.now(),
                dataPrevista,
                horarioPrevisto.trim(),
                StatusPedido.AGUARDANDO_CONFIRMACAO
        );
        String origem = (nomeEmpresa == null || nomeEmpresa.isBlank()) ? "Empresa" : nomeEmpresa;
        novo.registrarHistorico("Pedido cadastrado por " + origem + " com codigo " + codigo
                + " para " + novo.getDataHorarioResumo() + ".");
        listaPedidos.add(novo);
        salvar();
        return novo;
    }

    // Cliente confirma que estara disponivel
    public void marcarDisponivel(String pedidoId) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Este pedido ja foi entregue.");
        }
        p.setStatus(StatusPedido.CONFIRMADO);
        p.registrarHistorico("Cliente confirmou disponibilidade para " + p.getDataHorarioResumo() + ".");
        salvar();
    }

    // Cliente informa que nao estara disponivel
    public void marcarIndisponivel(String pedidoId, String motivo) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Este pedido ja foi entregue.");
        }
        p.setStatus(StatusPedido.INDISPONIVEL);
        String detalhe = (motivo == null || motivo.isBlank()) ? "Cliente informou indisponibilidade." : motivo.trim();
        p.setMotivoReagendamento(detalhe);
        p.registrarHistorico("Cliente marcou como indisponivel. Obs: " + detalhe);
        salvar();
    }

    // Cliente marca que ainda nao consegue confirmar (Pendente)
    public void marcarIndefinido(String pedidoId) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Este pedido ja foi entregue.");
        }
        p.setStatus(StatusPedido.PENDENTE);
        p.registrarHistorico("Cliente marcou que ainda nao consegue confirmar disponibilidade (Pendente).");
        salvar();
    }

    // Cliente solicita reagendamento informando nova data e horario
    public void solicitarReagendamento(String pedidoId, LocalDate novaData, String novoHorario, String motivo) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Nao e possivel reagendar um pedido ja entregue.");
        }
        if (novaData == null) {
            throw new PedidoInvalidoException("Escolha uma nova data para o reagendamento.");
        }
        if (novoHorario == null || novoHorario.isBlank()) {
            throw new PedidoInvalidoException("Informe o novo horario desejado.");
        }
        p.setDataSugerida(novaData);
        p.setHorarioSugerido(novoHorario.trim());
        p.setMotivoReagendamento(motivo == null ? "" : motivo.trim());
        p.setStatus(StatusPedido.REAGENDAMENTO_SOLICITADO);
        String obs = p.getMotivoReagendamento().isBlank() ? "" : " Motivo: " + p.getMotivoReagendamento();
        p.registrarHistorico("Cliente solicitou reagendamento para " + p.getSugestaoReagendamentoResumo() + "." + obs);
        salvar();
    }

    // Empresa aprova ou define a nova data do reagendamento
    public void aprovarReagendamento(String pedidoId, LocalDate dataConfirmada, String horarioConfirmado) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Pedido ja entregue nao pode ser reagendado.");
        }
        LocalDate dataFinal = dataConfirmada != null ? dataConfirmada : p.getDataSugerida();
        if (dataFinal == null) {
            throw new PedidoInvalidoException("Informe a nova data confirmada para o reagendamento.");
        }
        String horaFinal = (horarioConfirmado != null && !horarioConfirmado.isBlank())
                ? horarioConfirmado.trim()
                : (p.getHorarioSugerido().isBlank() ? p.getHorarioPrevisto() : p.getHorarioSugerido());

        p.setDataPrevista(dataFinal);
        p.setHorarioPrevisto(horaFinal);
        p.setDataSugerida(null);
        p.setHorarioSugerido("");
        p.setFoiReagendado(true);
        p.setStatus(StatusPedido.REAGENDADO);
        p.registrarHistorico("Empresa aprovou reagendamento. Nova previsao: " + p.getDataHorarioResumo() + ".");
        salvar();
    }

    // Empresa atribui ou reatribui o entregador do pedido
    public void reatribuirEntregador(String pedidoId, String novoEntregadorId, String nomeEntregador) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Pedido ja entregue nao pode mudar de entregador.");
        }
        p.setEntregadorId(novoEntregadorId);
        String nome = (nomeEntregador == null || nomeEntregador.isBlank()) ? "Sem entregador" : nomeEntregador;
        p.registrarHistorico("Pedido atribuido ao entregador: " + nome + ".");
        salvar();
    }

    // Empresa envia o pedido para tentativa de entrega (Em rota / tentativa)
    public void enviarParaTentativa(String pedidoId) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Este pedido ja foi entregue.");
        }
        if (p.getEntregadorId() == null || p.getEntregadorId().isBlank()) {
            throw new PedidoInvalidoException("Atribua um entregador antes de enviar o pedido para tentativa.");
        }
        p.setStatus(StatusPedido.EM_ROTA);
        p.registrarHistorico("Pedido liberado pela empresa para tentativa de entrega.");
        salvar();
    }

    // Entregador valida o codigo de confirmacao para concluir a entrega
    public void validarEConcluirEntrega(String pedidoId, String codigoDigitado,
                                        String recebidoPor, String nomeEntregador)
            throws CodigoConfirmacaoInvalidoException {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Esta entrega ja foi concluida.");
        }
        String informado = codigoDigitado == null ? "" : codigoDigitado.trim().toUpperCase();
        if (informado.isBlank() || !p.getCodigoConfirmacao().equalsIgnoreCase(informado)) {
            throw new CodigoConfirmacaoInvalidoException(
                    "Codigo de confirmacao invalido. Confira o codigo com o destinatario ou pessoa autorizada e tente novamente.");
        }
        String receptor = (recebidoPor == null || recebidoPor.isBlank()) ? "Destinatario" : recebidoPor.trim();
        String entregador = (nomeEntregador == null || nomeEntregador.isBlank()) ? "Entregador" : nomeEntregador.trim();

        p.setRecebidoPor(receptor);
        p.setStatus(StatusPedido.ENTREGUE);
        p.registrarHistorico("Entrega concluida por " + entregador + " com validacao do codigo "
                + p.getCodigoConfirmacao() + ". Recebido por: " + receptor + ".");
        salvar();
    }

    // Entregador registra tentativa malsucedida informando o motivo
    public void registrarTentativaMalsucedida(String pedidoId, String motivo,
                                              String observacao, String nomeEntregador) {
        Pedido p = exigirPedido(pedidoId);
        if (p.getStatus() == StatusPedido.ENTREGUE) {
            throw new PedidoInvalidoException("Nao e possivel registrar insucesso em pedido ja entregue.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new PedidoInvalidoException("Selecione ou informe o motivo da tentativa malsucedida.");
        }
        String motivoLimpo = motivo.trim();
        String obs = (observacao == null || observacao.isBlank()) ? "" : " (" + observacao.trim() + ")";
        String entregador = (nomeEntregador == null || nomeEntregador.isBlank()) ? "Entregador" : nomeEntregador.trim();

        p.adicionarMotivoInsucesso(motivoLimpo);
        p.setStatus(StatusPedido.NAO_REALIZADO);
        p.registrarHistorico("Tentativa malsucedida registrada por " + entregador
                + ". Motivo: " + motivoLimpo + obs + ".");
        salvar();
    }

    public ArrayList<Pedido> listarPorEmpresa(String empresaId) {
        ArrayList<Pedido> resultado = new ArrayList<>();
        for (Pedido p : listaPedidos) {
            if (p.getEmpresaId().equals(empresaId)) {
                resultado.add(p);
            }
        }
        return resultado;
    }

    public ArrayList<Pedido> listarPorCliente(String clienteId) {
        ArrayList<Pedido> resultado = new ArrayList<>();
        for (Pedido p : listaPedidos) {
            if (p.getClienteId().equals(clienteId)) {
                resultado.add(p);
            }
        }
        return resultado;
    }

    public ArrayList<Pedido> listarPorEntregador(String entregadorId) {
        ArrayList<Pedido> resultado = new ArrayList<>();
        for (Pedido p : listaPedidos) {
            if (entregadorId != null && entregadorId.equals(p.getEntregadorId())) {
                resultado.add(p);
            }
        }
        // ordena por prioridade de status e depois por data prevista
        ordenarPedidosParaEntregador(resultado);
        return resultado;
    }

    private void ordenarPedidosParaEntregador(ArrayList<Pedido> lista) {
        for (int i = 0; i < lista.size() - 1; i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                Pedido a = lista.get(i);
                Pedido b = lista.get(j);
                int prioA = prioridadeEntregador(a.getStatus());
                int prioB = prioridadeEntregador(b.getStatus());
                boolean trocar = false;
                if (prioB < prioA) {
                    trocar = true;
                } else if (prioB == prioA && b.getDataPrevista().isBefore(a.getDataPrevista())) {
                    trocar = true;
                }
                if (trocar) {
                    lista.set(i, b);
                    lista.set(j, a);
                }
            }
        }
    }

    private int prioridadeEntregador(StatusPedido status) {
        if (status == StatusPedido.EM_ROTA) return 1;
        if (status == StatusPedido.CONFIRMADO) return 2;
        if (status == StatusPedido.REAGENDADO) return 3;
        if (status == StatusPedido.AGUARDANDO_CONFIRMACAO) return 4;
        if (status == StatusPedido.PENDENTE) return 5;
        if (status == StatusPedido.REAGENDAMENTO_SOLICITADO) return 6;
        if (status == StatusPedido.INDISPONIVEL) return 7;
        if (status == StatusPedido.NAO_REALIZADO) return 8;
        return 9;
    }

    // Gera lembretes e avisos para o painel do cliente
    public ArrayList<String> gerarNotificacoesCliente(String clienteId) {
        ArrayList<String> avisos = new ArrayList<>();
        for (Pedido p : listarPorCliente(clienteId)) {
            if (p.getStatus() == StatusPedido.AGUARDANDO_CONFIRMACAO || p.getStatus() == StatusPedido.PENDENTE) {
                avisos.add("Lembrete: confirme sua disponibilidade para \"" + p.getDescricao()
                        + "\" prevista para " + p.getDataHorarioResumo() + ".");
            } else if (p.getStatus() == StatusPedido.REAGENDADO) {
                avisos.add("Reagendamento aprovado: \"" + p.getDescricao()
                        + "\" foi remarcado para " + p.getDataHorarioResumo() + ".");
            } else if (p.getStatus() == StatusPedido.EM_ROTA) {
                avisos.add("Entrega em andamento: tenha em maos o codigo " + p.getCodigoConfirmacao()
                        + " para \"" + p.getDescricao() + "\".");
            } else if (p.getStatus() == StatusPedido.NAO_REALIZADO) {
                avisos.add("Tentativa anterior nao concluida em \"" + p.getDescricao()
                        + "\". Voce pode solicitar um reagendamento.");
            }
        }
        return avisos;
    }

    // Calcula todos os indicadores da tela de Dashboard da Empresa usando apenas ArrayList
    public ResumoIndicadores calcularIndicadores(String empresaId, String periodo, List<Entregador> entregadores) {
        ArrayList<Pedido> filtrados = filtrarPorPeriodo(listarPorEmpresa(empresaId), periodo);

        int totalCadastrados = filtrados.size();
        int concluidas = 0;
        int naoRealizadas = 0;
        int reagendados = 0;
        int emAndamento = 0;

        ArrayList<MotivoFrequencia> listaMotivos = new ArrayList<>();

        for (Pedido p : filtrados) {
            if (p.getStatus() == StatusPedido.ENTREGUE) {
                concluidas++;
            } else if (p.getStatus() == StatusPedido.NAO_REALIZADO) {
                naoRealizadas++;
            } else {
                emAndamento++;
            }

            if (p.isFoiReagendado()
                    || p.getStatus() == StatusPedido.REAGENDADO
                    || p.getStatus() == StatusPedido.REAGENDAMENTO_SOLICITADO) {
                reagendados++;
            }

            for (String motivo : p.getMotivosInsucesso()) {
                contarMotivo(listaMotivos, motivo);
            }
        }

        // ordena motivos do mais frequente para o menos frequente
        for (int i = 0; i < listaMotivos.size() - 1; i++) {
            for (int j = i + 1; j < listaMotivos.size(); j++) {
                if (listaMotivos.get(j).getQuantidade() > listaMotivos.get(i).getQuantidade()) {
                    MotivoFrequencia temp = listaMotivos.get(i);
                    listaMotivos.set(i, listaMotivos.get(j));
                    listaMotivos.set(j, temp);
                }
            }
        }

        int finalizadas = concluidas + naoRealizadas;
        double percentualSucesso = finalizadas == 0 ? 0.0 : (concluidas * 100.0) / finalizadas;

        ArrayList<DesempenhoEntregador> listaDesempenho = new ArrayList<>();
        if (entregadores != null) {
            for (Entregador ent : entregadores) {
                int totalEnt = 0;
                int entConcluidas = 0;
                int entNaoRealizadas = 0;
                int entPendentes = 0;

                for (Pedido p : filtrados) {
                    if (ent.getId().equals(p.getEntregadorId())) {
                        totalEnt++;
                        if (p.getStatus() == StatusPedido.ENTREGUE) {
                            entConcluidas++;
                        } else if (p.getStatus() == StatusPedido.NAO_REALIZADO) {
                            entNaoRealizadas++;
                        } else {
                            entPendentes++;
                        }
                    }
                }
                int entFinalizadas = entConcluidas + entNaoRealizadas;
                double taxa = entFinalizadas == 0 ? 0.0 : (entConcluidas * 100.0) / entFinalizadas;
                listaDesempenho.add(new DesempenhoEntregador(
                        ent.getNome(), totalEnt, entConcluidas, entNaoRealizadas, entPendentes, taxa));
            }
        }

        return new ResumoIndicadores(totalCadastrados, concluidas, naoRealizadas, emAndamento,
                reagendados, percentualSucesso, listaMotivos, listaDesempenho);
    }

    private ArrayList<Pedido> filtrarPorPeriodo(ArrayList<Pedido> pedidos, String periodo) {
        if (periodo == null || periodo.equals("Todos os períodos")) {
            return pedidos;
        }
        LocalDate hoje = LocalDate.now();
        LocalDate limite = hoje;
        if (periodo.equals("Últimos 7 dias")) {
            limite = hoje.minusDays(7);
        } else if (periodo.equals("Últimos 30 dias")) {
            limite = hoje.minusDays(30);
        }

        ArrayList<Pedido> resultado = new ArrayList<>();
        for (Pedido p : pedidos) {
            LocalDate ref = p.getDataPrevista();
            if (periodo.equals("Hoje")) {
                if (ref.equals(hoje) || p.getDataCadastro().equals(hoje)) {
                    resultado.add(p);
                }
            } else {
                if (!ref.isBefore(limite) || !p.getDataCadastro().isBefore(limite)) {
                    resultado.add(p);
                }
            }
        }
        return resultado;
    }

    private void contarMotivo(ArrayList<MotivoFrequencia> lista, String motivo) {
        for (MotivoFrequencia item : lista) {
            if (item.getMotivo().equalsIgnoreCase(motivo)) {
                item.incrementar();
                return;
            }
        }
        lista.add(new MotivoFrequencia(motivo, 1));
    }

    // Classes simples de apoio para exibir os indicadores no dashboard
    public static class MotivoFrequencia {
        private String motivo;
        private int quantidade;

        public MotivoFrequencia(String motivo, int quantidade) {
            this.motivo = motivo;
            this.quantidade = quantidade;
        }

        public String getMotivo() {
            return motivo;
        }

        public int getQuantidade() {
            return quantidade;
        }

        public void incrementar() {
            this.quantidade++;
        }
    }

    public static class DesempenhoEntregador {
        private String nomeEntregador;
        private int totalAtribuidos;
        private int concluidas;
        private int naoRealizadas;
        private int pendentes;
        private double percentualSucesso;

        public DesempenhoEntregador(String nomeEntregador, int totalAtribuidos, int concluidas,
                                    int naoRealizadas, int pendentes, double percentualSucesso) {
            this.nomeEntregador = nomeEntregador;
            this.totalAtribuidos = totalAtribuidos;
            this.concluidas = concluidas;
            this.naoRealizadas = naoRealizadas;
            this.pendentes = pendentes;
            this.percentualSucesso = percentualSucesso;
        }

        public String getNomeEntregador() {
            return nomeEntregador;
        }

        public int getTotalAtribuidos() {
            return totalAtribuidos;
        }

        public int getConcluidas() {
            return concluidas;
        }

        public int getNaoRealizadas() {
            return naoRealizadas;
        }

        public int getPendentes() {
            return pendentes;
        }

        public double getPercentualSucesso() {
            return percentualSucesso;
        }

        public String getPercentualFormatado() {
            return String.format("%.1f%%", percentualSucesso);
        }
    }

    public static class ResumoIndicadores {
        private int totalCadastrados;
        private int concluidas;
        private int naoRealizadas;
        private int emAndamento;
        private int reagendados;
        private double percentualSucesso;
        private ArrayList<MotivoFrequencia> motivosFrequentes;
        private ArrayList<DesempenhoEntregador> desempenhoEntregadores;

        public ResumoIndicadores(int totalCadastrados, int concluidas, int naoRealizadas,
                                 int emAndamento, int reagendados, double percentualSucesso,
                                 ArrayList<MotivoFrequencia> motivosFrequentes,
                                 ArrayList<DesempenhoEntregador> desempenhoEntregadores) {
            this.totalCadastrados = totalCadastrados;
            this.concluidas = concluidas;
            this.naoRealizadas = naoRealizadas;
            this.emAndamento = emAndamento;
            this.reagendados = reagendados;
            this.percentualSucesso = percentualSucesso;
            this.motivosFrequentes = motivosFrequentes;
            this.desempenhoEntregadores = desempenhoEntregadores;
        }

        public int getTotalCadastrados() {
            return totalCadastrados;
        }

        public int getConcluidas() {
            return concluidas;
        }

        public int getNaoRealizadas() {
            return naoRealizadas;
        }

        public int getEmAndamento() {
            return emAndamento;
        }

        public int getReagendados() {
            return reagendados;
        }

        public double getPercentualSucesso() {
            return percentualSucesso;
        }

        public ArrayList<MotivoFrequencia> getMotivosFrequentes() {
            return motivosFrequentes;
        }

        public ArrayList<DesempenhoEntregador> getDesempenhoEntregadores() {
            return desempenhoEntregadores;
        }
    }
}
