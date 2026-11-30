package com.safeway.financial.presentation.dto.response;

import com.safeway.financial.domain.enums.StatusPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record GuardianMensalidadeResponse(
        UUID id,
        UUID alunoId,
        String nomeAluno,
        BigDecimal valorMensalidade,
        LocalDate dataVencimento,
        StatusPagamento status,
        BigDecimal valorPago,
        LocalDate dataPagamento,
        String motoristaNome,
        String motoristaChavePix
) {
}
