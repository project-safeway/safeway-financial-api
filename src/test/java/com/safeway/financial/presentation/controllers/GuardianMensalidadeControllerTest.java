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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        when(mensalidadeRepository.buscarPorAlunoId(alunoId)).thenReturn(List.of(m1, m2));

        ResponseEntity<List<GuardianMensalidadeResponse>> response = controller.listarMensalidadesDosFilhos(null);

        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertEquals(LocalDate.of(2026, 11, 10), response.getBody().get(0).dataVencimento());
        assertEquals("carlos@pix.com", response.getBody().get(0).motoristaChavePix());
        assertEquals(StatusPagamento.PAGO, response.getBody().get(1).status());
    }

    @Test
    void bloqueiaPerfilNaoResponsavelEAlunoNaoVinculado() {
        autenticar("DRIVER");
        assertThrows(OperationNotAllowedException.class, () -> controller.listarMensalidadesDosFilhos(null));

        autenticar("GUARDIAN");
        UUID meuAluno = UUID.randomUUID();
        when(guardianPortalClient.listarMeusAlunos()).thenReturn(List.of(
                new GuardianPortalClient.GuardianStudentResponse(meuAluno, "Enzo", "Carlos", null)
        ));
        assertThrows(OperationNotAllowedException.class,
                () -> controller.listarMensalidadesDosFilhos(UUID.randomUUID()));
    }

    private void autenticar(String role) {
        Jwt jwt = Jwt.withTokenValue("tok").header("alg", "RS256")
                .subject(UUID.randomUUID().toString()).claim("role", role).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
