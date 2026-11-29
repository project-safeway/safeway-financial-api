package com.safeway.financial.application.usecases.pagamento.impl;

import com.safeway.financial.application.dto.PagamentoDTO;
import com.safeway.financial.application.ports.output.UsuarioGateway;
import com.safeway.financial.application.usecases.pagamento.AtualizarPagamentoUseCase;
import com.safeway.financial.application.usecases.pagamento.BuscarPagamentoPorIdUseCase;
import com.safeway.financial.domain.entities.Pagamento;
import com.safeway.financial.domain.exceptions.OperationNotAllowedException;
import com.safeway.financial.domain.repositories.PagamentoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AtualizarPagamentoUseCaseImpl implements AtualizarPagamentoUseCase {

    private final PagamentoRepository pagamentoRepository;
    private final BuscarPagamentoPorIdUseCase buscarPagamentoPorIdUseCase;
    private final UsuarioGateway usuarioGateway;

    @Override
    public PagamentoDTO atualizarPagamento(UUID pagamentoId, Input input, UUID usuarioId) {
        if (!usuarioGateway.estaAtivo(usuarioId)) {
            log.error("Usuário com id: {} está inativo. Operação não permitida.", usuarioId);
            throw new OperationNotAllowedException("Usuário inativo. Não é possível atualizar o pagamento.");
        }

        if (input.valorPagamento() != null && input.valorPagamento().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor de pagamento deve ser maior que zero.");
        }

        if (input.descricao() != null && input.descricao().isBlank()) {
            throw new IllegalArgumentException("A descrição do pagamento não pode estar em branco.");
        }

        log.info("Iniciando atualizar pagamento: {}", input);

        PagamentoDTO dto = buscarPagamentoPorIdUseCase.buscarPagamentoPorId(pagamentoId, usuarioId);
        Pagamento pagamento = buscarPagamentoPorIdUseCase.converterParaDomain(dto);

        if (input.dataPagamento() != null) {
            pagamento.setDataPagamento(input.dataPagamento());
        }

        if (input.valorPagamento() != null) {
            pagamento.setValorPagamento(input.valorPagamento());
        }

        if (input.descricao() != null) {
            pagamento.setDescricao(input.descricao());
        }

        Pagamento pagamentoAtualizado = pagamentoRepository.salvar(pagamento);
        return converterParaDTO(pagamentoAtualizado);
    }

    private PagamentoDTO converterParaDTO(Pagamento pagamento) {
        return new PagamentoDTO(
                pagamento.getId(),
                pagamento.getUsuarioId(),
                pagamento.getDataPagamento(),
                pagamento.getValorPagamento(),
                pagamento.getDescricao()
        );
    }
}
