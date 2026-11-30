package com.safeway.financial.presentation.controllers;

import com.safeway.financial.domain.entities.Mensalidade;
import com.safeway.financial.domain.exceptions.OperationNotAllowedException;
import com.safeway.financial.domain.repositories.MensalidadeRepository;
import com.safeway.financial.infrastructure.http.clients.GuardianPortalClient;
import com.safeway.financial.presentation.dto.response.GuardianMensalidadeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/guardian/mensalidades")
@RequiredArgsConstructor
public class GuardianMensalidadeController {

    private final GuardianPortalClient guardianPortalClient;
    private final MensalidadeRepository mensalidadeRepository;

    @GetMapping
    public ResponseEntity<List<GuardianMensalidadeResponse>> listarMensalidadesDosFilhos(
            @RequestParam(required = false) UUID alunoId) {

        exigirPerfilResponsavel();

        List<GuardianPortalClient.GuardianStudentResponse> alunos = guardianPortalClient.listarMeusAlunos();
        if (alunos == null || alunos.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }

        Map<UUID, GuardianPortalClient.GuardianStudentResponse> porId = alunos.stream()
                .filter(a -> a.studentId() != null)
                .collect(Collectors.toMap(
                        GuardianPortalClient.GuardianStudentResponse::studentId,
                        Function.identity(),
                        (a, b) -> a));

        List<UUID> alvos;
        if (alunoId != null) {
            if (!porId.containsKey(alunoId)) {
                throw new OperationNotAllowedException("Aluno não vinculado ao responsável autenticado.");
            }
            alvos = List.of(alunoId);
        } else {
            alvos = new ArrayList<>(porId.keySet());
        }

        List<GuardianMensalidadeResponse> resposta = new ArrayList<>();
        for (UUID idAluno : alvos) {
            GuardianPortalClient.GuardianStudentResponse info = porId.get(idAluno);
            for (Mensalidade m : mensalidadeRepository.buscarPorAlunoId(idAluno)) {
                resposta.add(new GuardianMensalidadeResponse(
                        m.getId(),
                        m.getAlunoId(),
                        m.getNomeAluno() != null ? m.getNomeAluno() : info.studentName(),
                        m.getValorMensalidade(),
                        m.getDataVencimento(),
                        m.getStatus(),
                        m.getValorPago(),
                        m.getDataPagamento(),
                        info.driverName(),
                        info.driverPixKey()
                ));
            }
        }

        resposta.sort(Comparator.comparing(
                GuardianMensalidadeResponse::dataVencimento,
                Comparator.nullsLast(Comparator.reverseOrder())));

        return ResponseEntity.ok(resposta);
    }

    private void exigirPerfilResponsavel() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new OperationNotAllowedException("Acesso restrito a responsáveis autenticados.");
        }
        String role = jwt.getClaimAsString("role");
        if (!"GUARDIAN".equalsIgnoreCase(role)) {
            throw new OperationNotAllowedException("Acesso restrito ao perfil de responsável.");
        }
    }
}
