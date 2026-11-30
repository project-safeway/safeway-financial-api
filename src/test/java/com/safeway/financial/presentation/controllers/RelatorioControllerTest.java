package com.safeway.financial.presentation.controllers;

import com.safeway.financial.application.dto.MensalidadeDTO;
import com.safeway.financial.application.dto.PagamentoDTO;
import com.safeway.financial.application.ports.input.AuthenticationPort;
import com.safeway.financial.application.usecases.mensalidade.BuscarMensalidadesUseCase;
import com.safeway.financial.application.usecases.pagamento.BuscarPagamentoUseCase;
import com.safeway.financial.domain.enums.StatusPagamento;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelatorioControllerTest {

    @Mock
    private AuthenticationPort authenticationPort;
    @Mock
    private BuscarMensalidadesUseCase buscarMensalidadesUseCase;
    @Mock
    private BuscarPagamentoUseCase buscarPagamentoUseCase;
    @InjectMocks
    private RelatorioController controller;

    @Test
    void exportaCsvFluxoCaixaComResumoMensalidadesEDespesas() {
        UUID usuarioId = UUID.randomUUID();
        LocalDate inicio = LocalDate.of(2026, 11, 1);
        LocalDate fim = LocalDate.of(2026, 11, 30);

        when(authenticationPort.getCurrentUserId()).thenReturn(usuarioId);
        when(buscarMensalidadesUseCase.executar(any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new MensalidadeDTO(
                        UUID.randomUUID(), UUID.randomUUID(), "Enzo; Silva",
                        new BigDecimal("450.00"), LocalDate.of(2026, 11, 10),
                        StatusPagamento.PAGO, new BigDecimal("450.00"), LocalDate.of(2026, 11, 9)),
                new MensalidadeDTO(
                        UUID.randomUUID(), UUID.randomUUID(), "Valentina Souza",
                        new BigDecimal("400.00"), LocalDate.of(2026, 11, 15),
                        StatusPagamento.ATRASADO, null, null)
        )));
        when(buscarPagamentoUseCase.buscarPagamentos(any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new PagamentoDTO(
                        UUID.randomUUID(), usuarioId, LocalDate.of(2026, 11, 12),
                        new BigDecimal("180.50"), "Gasolina Posto Ipiranga")
        )));

        ResponseEntity<byte[]> response = controller.exportarFluxoCaixaCsv(inicio, fim);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        String csv = new String(response.getBody(), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("Receita Recebida;450,00"));
        assertTrue(csv.contains("A Receber;400,00"));
        assertTrue(csv.contains("Despesas Totais;180,50"));
        assertTrue(csv.contains("Saldo Liquido;269,50"));
        assertTrue(csv.contains("\"Enzo; Silva\""));
        assertTrue(csv.contains("Gasolina Posto Ipiranga;180,50"));
    }
}
