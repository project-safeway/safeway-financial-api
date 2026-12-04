package com.safeway.financial.presentation.dto.response;

import com.safeway.financial.domain.enums.StatusPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MensalidadeResponse(
        UUID id,
        UUID alunoId,
        String nomeAluno,
        LocalDate dataVencimento,
        BigDecimal valorMensalidade,
        StatusPagamento status,
        LocalDate dataPagamento,
        BigDecimal valorPago
) {
}
