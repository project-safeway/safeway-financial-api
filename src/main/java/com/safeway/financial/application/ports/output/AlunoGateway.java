package com.safeway.financial.application.ports.output;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlunoGateway {

    Optional<AlunoData> buscarPorId(UUID id);
    boolean estaAtivo(UUID id);
    List<AlunoData> buscarTodosAtivos();
    List<AlunoData> buscarPorIdEmLote(List<UUID> ids);

    record AlunoData(
            UUID id,
            String nome,
            BigDecimal valorMensalidade,
            Integer diaVencimento,
            Boolean ativo,
            UUID usuarioId
    ) {}

}
