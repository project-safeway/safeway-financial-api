package com.safeway.financial.application.usecases.mensalidade.impl;

import com.safeway.financial.application.dto.MensalidadeDTO;
import com.safeway.financial.application.ports.output.UsuarioGateway;
import com.safeway.financial.application.usecases.mensalidade.AplicarDescontoUseCase;
import com.safeway.financial.application.usecases.mensalidade.BuscarMensalidadePorIdUseCase;
import com.safeway.financial.domain.entities.Mensalidade;
import com.safeway.financial.domain.enums.StatusPagamento;
import com.safeway.financial.domain.exceptions.MensalidadeWithFinalStatusException;
import com.safeway.financial.domain.exceptions.OperationNotAlloyedException;
import com.safeway.financial.domain.exceptions.ValorDescontoNotValidException;
import com.safeway.financial.domain.repositories.MensalidadeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AplicarDescontoUseCaseImpl implements AplicarDescontoUseCase {

    private final MensalidadeRepository mensalidadeRepository;
    private final UsuarioGateway usuarioGateway;
    private final BuscarMensalidadePorIdUseCase buscarMensalidadePorIdUseCase;

    @Override
    public MensalidadeDTO aplicarDesconto(UUID mensalidadeId, BigDecimal valorDesconto, UUID usuarioId) {

        if (!usuarioGateway.estaAtivo(usuarioId)) {
            log.error("Usuário com id: {} está inativo. Operação não permitida.", usuarioId);
            throw new OperationNotAlloyedException("Usuário inativo. Não é possível aplicar o desconto a mensalidade.");
        }

        if (valorDesconto == null || valorDesconto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValorDescontoNotValidException("Valor de desconto deve ser maior que zero.");
        }

        MensalidadeDTO dto = buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId);
        Mensalidade mensalidade = buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId);

        validarStatusMensalidade(mensalidade);

        if (valorDesconto.compareTo(mensalidade.getValorMensalidade()) >= 0) {
            throw new ValorDescontoNotValidException("Valor de desconto não pode ser maior ou igual ao valor da mensalidade.");
        }

        mensalidade.aplicarDesconto(valorDesconto);
        mensalidadeRepository.salvar(mensalidade);
        return converterParaDTO(mensalidade);
    }

    private void validarStatusMensalidade(Mensalidade mensalidade) {
        if (mensalidade.getDataPagamento() != null || StatusPagamento.PAGO.equals(mensalidade.getStatus())) {
            log.error("Tentativa de aplicar desconto em mensalidade já paga. ID-MENSALIDADE: {}", mensalidade.getId());
            throw new MensalidadeWithFinalStatusException("Não é possível aplicar desconto em mensalidade já paga.");
        }

        if (StatusPagamento.CANCELADO.equals(mensalidade.getStatus())) {
            log.error("Tentativa de aplicar desconto em mensalidade cancelada. ID-MENSALIDADE: {}", mensalidade.getId());
            throw new MensalidadeWithFinalStatusException("Não é possível aplicar desconto em mensalidade cancelada.");
        }
    }

    private MensalidadeDTO converterParaDTO(Mensalidade mensalidade) {
        return new MensalidadeDTO(
                mensalidade.getId(),
                mensalidade.getAlunoId(),
                mensalidade.getNomeAluno(),
                mensalidade.getValorMensalidade(),
                mensalidade.getDataVencimento(),
                mensalidade.getStatus(),
                mensalidade.getValorPago(),
                mensalidade.getDataPagamento()
        );
    }
}
