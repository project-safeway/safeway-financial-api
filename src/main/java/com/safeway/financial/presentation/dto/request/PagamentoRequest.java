package com.safeway.financial.presentation.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PagamentoRequest(
        @NotNull(groups = OnCreate.class, message = "Data de pagamento é obrigatória")
        LocalDate dataPagamento,
        @NotNull(groups = OnCreate.class, message = "Valor de pagamento é obrigatório")
        @Positive(groups = {Default.class, OnCreate.class}, message = "Valor de pagamento deve ser maior que zero")
        BigDecimal valorPagamento,
        @NotBlank(groups = OnCreate.class, message = "Descrição do pagamento é obrigatória")
        @Size(max = 255, groups = {Default.class, OnCreate.class}, message = "Descrição deve ter no máximo 255 caracteres")
        String descricao
) {

    public interface OnCreate {
    }
}
