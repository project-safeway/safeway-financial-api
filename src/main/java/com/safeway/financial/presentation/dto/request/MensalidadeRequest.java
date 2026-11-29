package com.safeway.financial.presentation.dto.request;

import com.safeway.financial.domain.enums.StatusPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MensalidadeRequest(
        UUID alunoId,
        BigDecimal valorMensalidade,
        LocalDate dataVencimento,
        StatusPagamento status,
        BigDecimal valorPago,
        LocalDate dataPagamento
) {
}
