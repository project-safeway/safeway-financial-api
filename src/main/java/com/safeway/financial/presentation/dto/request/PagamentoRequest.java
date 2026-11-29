package com.safeway.financial.presentation.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PagamentoRequest(
        LocalDate dataPagamento,
        BigDecimal valorPagamento,
        String descricao
) {
}
