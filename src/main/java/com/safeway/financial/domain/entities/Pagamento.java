package com.safeway.financial.domain.entities;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public class Pagamento {

    private UUID id;
    private UUID usuarioId;
    private LocalDate dataPagamento;
    private BigDecimal valorPagamento;
    private String descricao;

    public Pagamento() {
    }

    public Pagamento(UUID id, UUID usuarioId, LocalDate dataPagamento, BigDecimal valorPagamento, String descricao) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.dataPagamento = dataPagamento;
        this.valorPagamento = valorPagamento;
        this.descricao = descricao;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public LocalDate getDataPagamento() {
        return dataPagamento;
    }

    public void setDataPagamento(LocalDate dataPagamento) {
        this.dataPagamento = dataPagamento;
    }

    public BigDecimal getValorPagamento() {
        return valorPagamento;
    }

    public void setValorPagamento(BigDecimal valorPagamento) {
        this.valorPagamento = valorPagamento;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }
}
