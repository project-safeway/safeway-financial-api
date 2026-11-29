package com.safeway.financial.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PagamentoDTO(
        UUID id,
        UUID usuarioId,
        LocalDate dataPagamento,
        BigDecimal valorPagamento,
        String descricao
) {
}
