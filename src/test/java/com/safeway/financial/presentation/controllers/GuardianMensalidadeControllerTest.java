package com.safeway.financial.presentation.controllers;

import com.safeway.financial.domain.entities.Mensalidade;
import com.safeway.financial.domain.enums.StatusPagamento;
import com.safeway.financial.domain.exceptions.OperationNotAllowedException;
import com.safeway.financial.domain.repositories.MensalidadeRepository;
import com.safeway.financial.infrastructure.http.clients.GuardianPortalClient;
import com.safeway.financial.presentation.dto.response.GuardianMensalidadeResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GuardianMensalidadeControllerTest {

    @Mock
    private GuardianPortalClient guardianPortalClient;
    @Mock
    private MensalidadeRepository mensalidadeRepository;
    @InjectMocks
    private GuardianMensalidadeController controller;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @SuppressWarnings("unchecked")
    void listaMensalidadesDosFilhosComChavePixDoMotoristaOrdenadasPorVencimentoDesc() {
        autenticar("GUARDIAN");
        UUID alunoId = UUID.randomUUID();
        when(guardianPortalClient.listarMeusAlunos()).thenReturn(List.of(
                new GuardianPortalClient.GuardianStudentResponse(
                        alunoId, "Enzo Silva", "Carlos Motorista", "carlos@pix.com")
        ));

        Mensalidade m1 = new Mensalidade(
                UUID.randomUUID(), alunoId, UUID.randomUUID(), "Enzo Silva",
                LocalDate.of(2026, 10, 10), new BigDecimal("450.00"),
                StatusPagamento.PAGO, LocalDate.of(2026, 10, 8), new BigDecimal("450.00"));
        Mensalidade m2 = new Mensalidade(
                UUID.randomUUID(), alunoId, UUID.randomUUID(), "Enzo Silva",
                LocalDate.of(2026, 11, 10), new BigDecimal("450.00"),
                StatusPagamento.PENDENTE, null, null);
        when(mensalidadeRepository.buscarPorAlunosIds(any(Collection.class), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(m1, m2)));

        ResponseEntity<?> response = controller.listarMensalidadesDosFilhos(null, null, null, null);

        List<GuardianMensalidadeResponse> body = assertInstanceOf(List.class, response.getBody());
        assertEquals(2, body.size());
        assertEquals(LocalDate.of(2026, 11, 10), body.get(0).dataVencimento());
        assertEquals("carlos@pix.com", body.get(0).motoristaChavePix());
        assertEquals(StatusPagamento.PAGO, body.get(1).status());
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtraPorAnoERetornaPaginaQuandoPaginacaoEhInformada() {
        autenticar("GUARDIAN");
        UUID alunoId = UUID.randomUUID();
        when(guardianPortalClient.listarMeusAlunos()).thenReturn(List.of(
                new GuardianPortalClient.GuardianStudentResponse(
                        alunoId, "Enzo Silva", "Carlos Motorista", "carlos@pix.com")
        ));

        Mensalidade m2025 = new Mensalidade(
                UUID.randomUUID(), alunoId, UUID.randomUUID(), "Enzo Silva",
                LocalDate.of(2025, 12, 10), new BigDecimal("420.00"),
                StatusPagamento.PAGO, LocalDate.of(2025, 12, 9), new BigDecimal("420.00"));
        when(mensalidadeRepository.buscarPorAlunosIds(
                any(Collection.class),
                eq(LocalDate.of(2025, 1, 1)),
                eq(LocalDate.of(2025, 12, 31)),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(m2025), PageRequest.of(1, 10), 11));

        ResponseEntity<?> response = controller.listarMensalidadesDosFilhos(null, 2025, 1, 10);

        Page<GuardianMensalidadeResponse> page = assertInstanceOf(Page.class, response.getBody());
        assertEquals(1, page.getContent().size());
        assertEquals(11, page.getTotalElements());
        assertEquals(1, page.getNumber());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(mensalidadeRepository).buscarPorAlunosIds(
                any(Collection.class),
                eq(LocalDate.of(2025, 1, 1)),
                eq(LocalDate.of(2025, 12, 31)),
                pageableCaptor.capture());
        assertTrue(pageableCaptor.getValue().isPaged());
        assertEquals(1, pageableCaptor.getValue().getPageNumber());
        assertEquals(10, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void bloqueiaPerfilNaoResponsavelAlunoNaoVinculadoEAnoInvalido() {
        autenticar("DRIVER");
        assertThrows(OperationNotAllowedException.class,
                () -> controller.listarMensalidadesDosFilhos(null, null, null, null));

        autenticar("GUARDIAN");
        assertThrows(IllegalArgumentException.class,
                () -> controller.listarMensalidadesDosFilhos(null, 1800, 0, 20));

        UUID meuAluno = UUID.randomUUID();
        when(guardianPortalClient.listarMeusAlunos()).thenReturn(List.of(
                new GuardianPortalClient.GuardianStudentResponse(meuAluno, "Enzo", "Carlos", null)
        ));
        assertThrows(OperationNotAllowedException.class,
                () -> controller.listarMensalidadesDosFilhos(UUID.randomUUID(), 2026, 0, 20));

        when(guardianPortalClient.listarMeusAlunos()).thenReturn(List.of());
        ResponseEntity<?> vazia = controller.listarMensalidadesDosFilhos(null, 2026, 0, 20);
        assertNotNull(vazia.getBody());
        Page<?> pageVazia = assertInstanceOf(Page.class, vazia.getBody());
        assertTrue(pageVazia.isEmpty());
    }

    private void autenticar(String role) {
        Jwt jwt = Jwt.withTokenValue("tok").header("alg", "RS256")
                .subject(UUID.randomUUID().toString()).claim("role", role).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
