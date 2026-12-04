package com.safeway.financial.presentation.controllers;

import com.safeway.financial.domain.entities.Mensalidade;
import com.safeway.financial.domain.exceptions.OperationNotAllowedException;
import com.safeway.financial.domain.repositories.MensalidadeRepository;
import com.safeway.financial.infrastructure.http.clients.GuardianPortalClient;
import com.safeway.financial.presentation.dto.response.GuardianMensalidadeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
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

    private static final int ANO_MINIMO = 1900;
    private static final int ANO_MAXIMO = 2100;
    private static final int TAMANHO_PADRAO = 20;
    private static final int TAMANHO_MAXIMO = 100;
    private static final Sort ORDENACAO_PADRAO = Sort.by(Sort.Direction.DESC, "dataVencimento");

    private final GuardianPortalClient guardianPortalClient;
    private final MensalidadeRepository mensalidadeRepository;

    @GetMapping
    public ResponseEntity<?> listarMensalidadesDosFilhos(
            @RequestParam(required = false) UUID alunoId,
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {

        exigirPerfilResponsavel();
        validarAno(ano);

        boolean paginado = page != null || size != null;
        Pageable pageable = paginado ? criarPageable(page, size) : Pageable.unpaged(ORDENACAO_PADRAO);

        List<GuardianPortalClient.GuardianStudentResponse> alunos = guardianPortalClient.listarMeusAlunos();
        if (alunos == null || alunos.isEmpty()) {
            return ResponseEntity.ok(paginado ? Page.empty(pageable) : List.of());
        }

        Map<UUID, GuardianPortalClient.GuardianStudentResponse> porId = alunos.stream()
                .filter(a -> a.studentId() != null)
                .collect(Collectors.toMap(
                        GuardianPortalClient.GuardianStudentResponse::studentId,
                        Function.identity(),
                        (a, b) -> a));

        List<UUID> alvos = resolverAlunosAlvo(alunoId, porId);
        LocalDate inicio = ano != null ? LocalDate.of(ano, 1, 1) : null;
        LocalDate fim = ano != null ? LocalDate.of(ano, 12, 31) : null;

        Page<GuardianMensalidadeResponse> resultado = mensalidadeRepository
                .buscarPorAlunosIds(alvos, inicio, fim, pageable)
                .map(m -> toResponse(m, porId.get(m.getAlunoId())));

        if (paginado) {
            return ResponseEntity.ok(resultado);
        }

        List<GuardianMensalidadeResponse> lista = new ArrayList<>(resultado.getContent());
        lista.sort(Comparator.comparing(
                GuardianMensalidadeResponse::dataVencimento,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return ResponseEntity.ok(lista);
    }

    private List<UUID> resolverAlunosAlvo(
            UUID alunoId,
            Map<UUID, GuardianPortalClient.GuardianStudentResponse> porId) {
        if (alunoId != null) {
            if (!porId.containsKey(alunoId)) {
                throw new OperationNotAllowedException("Aluno não vinculado ao responsável autenticado.");
            }
            return List.of(alunoId);
        }
        return new ArrayList<>(porId.keySet());
    }

    private GuardianMensalidadeResponse toResponse(
            Mensalidade m,
            GuardianPortalClient.GuardianStudentResponse info) {
        String nomeAluno = m.getNomeAluno() != null
                ? m.getNomeAluno()
                : (info != null ? info.studentName() : null);
        return new GuardianMensalidadeResponse(
                m.getId(),
                m.getAlunoId(),
                nomeAluno,
                m.getValorMensalidade(),
                m.getDataVencimento(),
                m.getStatus(),
                m.getValorPago(),
                m.getDataPagamento(),
                info != null ? info.driverName() : null,
                info != null ? info.driverPixKey() : null
        );
    }

    private Pageable criarPageable(Integer page, Integer size) {
        int pagina = page != null ? Math.max(page, 0) : 0;
        int tamanho = size != null ? Math.min(Math.max(size, 1), TAMANHO_MAXIMO) : TAMANHO_PADRAO;
        return PageRequest.of(pagina, tamanho, ORDENACAO_PADRAO);
    }

    private void validarAno(Integer ano) {
        if (ano != null && (ano < ANO_MINIMO || ano > ANO_MAXIMO)) {
            throw new IllegalArgumentException("Ano inválido. Informe um ano entre 1900 e 2100.");
        }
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
