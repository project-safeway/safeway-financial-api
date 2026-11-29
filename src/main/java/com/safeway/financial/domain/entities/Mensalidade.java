package com.safeway.financial.domain.entities;

import com.safeway.financial.domain.enums.StatusPagamento;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

public class Mensalidade {

    private UUID id;
    private UUID alunoId;
    private UUID usuarioId;
    private String nomeAluno;
    private LocalDate dataVencimento;
    private BigDecimal valorMensalidade;
    private StatusPagamento status;
    private LocalDate dataPagamento;
    private BigDecimal valorPago;

    public Mensalidade() {

    }

    public Mensalidade(UUID id, UUID alunoId, UUID usuarioId, String nomeAluno, LocalDate dataVencimento,
                       BigDecimal valorMensalidade, StatusPagamento status, LocalDate dataPagamento, BigDecimal valorPago) {
        this.id = id;
        this.alunoId = alunoId;
        this.usuarioId = usuarioId;
        this.nomeAluno = nomeAluno;
        this.dataVencimento = dataVencimento;
        this.valorMensalidade = valorMensalidade;
        this.status = status;
        this.dataPagamento = dataPagamento;
        this.valorPago = valorPago;
    }

    public Mensalidade(UUID id, UUID alunoId, String nomeAluno, LocalDate dataVencimento,
                       BigDecimal valorMensalidade, StatusPagamento status, LocalDate dataPagamento, BigDecimal valorPago) {
        this(id, alunoId, null, nomeAluno, dataVencimento, valorMensalidade, status, dataPagamento, valorPago);
    }

    public UUID getId() {
        return id;
    }

    public UUID getAlunoId() {
        return alunoId;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public String getNomeAluno() {
        return nomeAluno;
    }

    public LocalDate getDataVencimento() {
        return dataVencimento;
    }

    public BigDecimal getValorMensalidade() {
        return valorMensalidade;
    }

    public StatusPagamento getStatus() {
        return status;
    }

    public LocalDate getDataPagamento() {
        return dataPagamento;
    }

    public BigDecimal getValorPago() {
        return valorPago;
    }

    public void marcarComoPago(LocalDate dataPagamento) {
        this.dataPagamento = dataPagamento;
        this.valorPago = valorMensalidade;
        this.status = StatusPagamento.PAGO;
    }

    public boolean estaAtrasada() {
        return LocalDate.now().isAfter(this.dataVencimento) &&
                StatusPagamento.PENDENTE.equals(this.status);
    }

    public void marcarComoAtrasada() {
        if (estaAtrasada()) {
            this.status = StatusPagamento.ATRASADO;
        }
    }

    public void marcarComoCancelada() {
        this.status = StatusPagamento.CANCELADO;
    }

    public void aplicarDesconto(BigDecimal valorDesconto) {
        this.valorMensalidade = this.valorMensalidade.subtract(valorDesconto).setScale(2, RoundingMode.HALF_UP);
        if (valorPago != null && valorMensalidade.compareTo(valorPago) == 0) {
            this.status = StatusPagamento.PAGO;
        }
    }

    public void alterarValorMensalidade(BigDecimal valorMensalidade) {
        this.valorMensalidade = valorMensalidade;
        if (valorMensalidade != null && valorPago != null && valorMensalidade.compareTo(valorPago) == 0) {
            this.status = StatusPagamento.PAGO;
        }
    }

    public void alterarDataVencimento(LocalDate dataVencimento) {
        this.dataVencimento = dataVencimento;
        marcarComoAtrasada(); // Não precisa verificar se já está atrasada, pois o método marcarComoAtrasada() já faz essa verificação
    }
}
