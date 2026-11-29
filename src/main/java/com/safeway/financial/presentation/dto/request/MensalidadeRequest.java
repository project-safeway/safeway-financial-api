package com.safeway.financial.presentation.dto.request;

import com.safeway.financial.domain.enums.StatusPagamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MensalidadeRequest(
        @NotNull(message = "ID do aluno é obrigatório")
        UUID alunoId,
        @NotNull(message = "Valor da mensalidade é obrigatório")
        @Positive(message = "Valor da mensalidade deve ser maior que zero")
        BigDecimal valorMensalidade,
        @NotNull(message = "Data de vencimento é obrigatória")
        LocalDate dataVencimento,
        StatusPagamento status,
        @PositiveOrZero(message = "Valor pago não pode ser negativo")
        BigDecimal valorPago,
        LocalDate dataPagamento
) {
}
