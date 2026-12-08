package com.rotacerta.service;

import com.rotacerta.model.Entregador;
import com.rotacerta.model.Pedido;
import com.rotacerta.model.StatusPedido;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IndicadoresResumoTest {

    @Test
    void deveCalcularTaxaZeroSemDivisaoPorZeroQuandoListaVazia() {
        IndicadoresResumo resumo = IndicadoresResumo.calcular(List.of(), "Todos os períodos", List.of());

        assertEquals(0, resumo.totalCadastrados);
        assertEquals(0.0, resumo.percentualSucesso, 0.001);
        assertTrue(resumo.motivos.isEmpty());
    }

    @Test
    void deveAgruparMotivosNormalizandoAcentosEFiltrarPorPeriodo() {
        LocalDate hoje = LocalDate.now();
        Entregador ent = new Entregador("ENT-1", "Lucas", "111", "77", "l@r.com", "123", "Moto", true);

        Pedido p1 = new Pedido("PED-1", "A", "RC-1111", "EMP-1", "CLI-1", "ENT-1", "Rua 1", hoje, hoje, "08:00 - 12:00", StatusPedido.ENTREGUE);

        Pedido p2 = new Pedido("PED-2", "B", "RC-2222", "EMP-1", "CLI-1", "ENT-1", "Rua 1", hoje, hoje, "08:00 - 12:00", StatusPedido.NAO_REALIZADO);
        p2.adicionarMotivoInsucesso("Destinatário ausente");

        Pedido p3 = new Pedido("PED-3", "C", "RC-3333", "EMP-1", "CLI-1", "ENT-1", "Rua 1", hoje.minusDays(20), hoje.minusDays(20), "08:00 - 12:00", StatusPedido.NAO_REALIZADO);
        p3.adicionarMotivoInsucesso("destinatario ausente");
        p3.adicionarMotivoInsucesso("Local fechado");

        IndicadoresResumo todos = IndicadoresResumo.calcular(List.of(p1, p2, p3), "Todos os períodos", List.of(ent));
        assertEquals(3, todos.totalCadastrados);
        assertEquals(1, todos.concluidas);
        assertEquals(2, todos.naoRealizadas);
        assertEquals(33.33, todos.percentualSucesso, 0.1);
        assertEquals("Destinatário ausente", todos.motivos.get(0).motivo);
        assertEquals(2, todos.motivos.get(0).quantidade);

        IndicadoresResumo ultimos7Dias = IndicadoresResumo.calcular(List.of(p1, p2, p3), "Últimos 7 dias", List.of(ent));
        assertEquals(2, ultimos7Dias.totalCadastrados);
        assertEquals(50.0, ultimos7Dias.percentualSucesso, 0.01);

        assertThrows(IllegalArgumentException.class, () ->
                IndicadoresResumo.calcular(List.of(p1), "Período Inexistente", List.of(ent)));
    }
}