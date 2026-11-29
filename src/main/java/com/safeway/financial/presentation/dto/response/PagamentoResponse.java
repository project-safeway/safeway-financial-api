package com.safeway.financial.presentation.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PagamentoResponse(
        UUID id,
        LocalDate dataPagamento,
        BigDecimal valorPagamento,
        String descricao
) {
}
