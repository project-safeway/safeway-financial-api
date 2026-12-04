package com.safeway.financial.presentation.controllers;

import com.safeway.financial.application.dto.PagamentoDTO;
import com.safeway.financial.application.ports.input.AuthenticationPort;
import com.safeway.financial.application.usecases.mensalidade.AplicarDescontoUseCase;
import com.safeway.financial.application.usecases.mensalidade.BuscarMensalidadePorIdUseCase;
import com.safeway.financial.application.usecases.mensalidade.BuscarMensalidadesUseCase;
import com.safeway.financial.application.usecases.mensalidade.CancelarMensalidadeUseCase;
import com.safeway.financial.application.usecases.mensalidade.CriarMensalidadeUseCase;
import com.safeway.financial.application.usecases.mensalidade.PagarMensalidadeUseCase;
import com.safeway.financial.application.usecases.pagamento.AtualizarPagamentoUseCase;
import com.safeway.financial.application.usecases.pagamento.BuscarPagamentoPorIdUseCase;
import com.safeway.financial.application.usecases.pagamento.BuscarPagamentoUseCase;
import com.safeway.financial.application.usecases.pagamento.DeletarPagamentoUseCase;
import com.safeway.financial.application.usecases.pagamento.RegistrarPagamentoUseCase;
import com.safeway.financial.presentation.dto.response.PagamentoResponse;
import com.safeway.financial.presentation.handler.GlobalExceptionHandler;
import com.safeway.financial.presentation.mappers.MensalidadeControllerMapper;
import com.safeway.financial.presentation.mappers.PagamentoControllerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ControllerValidationTest {

    @Mock
    private AuthenticationPort authenticationPort;
    @Mock
    private BuscarMensalidadesUseCase buscarMensalidadesUseCase;
    @Mock
    private BuscarMensalidadePorIdUseCase buscarMensalidadePorIdUseCase;
    @Mock
    private PagarMensalidadeUseCase pagarMensalidadeUseCase;
    @Mock
    private CancelarMensalidadeUseCase cancelarMensalidadeUseCase;
    @Mock
    private AplicarDescontoUseCase aplicarDescontoUseCase;
    @Mock
    private CriarMensalidadeUseCase criarMensalidadeUseCase;
    @Mock
    private MensalidadeControllerMapper mensalidadeMapper;

    @Mock
    private RegistrarPagamentoUseCase registrarPagamentoUseCase;
    @Mock
    private BuscarPagamentoPorIdUseCase buscarPagamentoPorIdUseCase;
    @Mock
    private BuscarPagamentoUseCase buscarPagamentoUseCase;
    @Mock
    private AtualizarPagamentoUseCase atualizarPagamentoUseCase;
    @Mock
    private DeletarPagamentoUseCase deletarPagamentoUseCase;
    @Mock
    private PagamentoControllerMapper pagamentoMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        MensalidadeController mensalidadeController = new MensalidadeController(
                authenticationPort,
                buscarMensalidadesUseCase,
                buscarMensalidadePorIdUseCase,
                pagarMensalidadeUseCase,
                cancelarMensalidadeUseCase,
                aplicarDescontoUseCase,
                criarMensalidadeUseCase,
                mensalidadeMapper
        );
        PagamentoController pagamentoController = new PagamentoController(
                authenticationPort,
                registrarPagamentoUseCase,
                buscarPagamentoPorIdUseCase,
                buscarPagamentoUseCase,
                atualizarPagamentoUseCase,
                deletarPagamentoUseCase,
                pagamentoMapper
        );
        mockMvc = MockMvcBuilders.standaloneSetup(mensalidadeController, pagamentoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/mensalidades/criar deve retornar 400 quando campos obrigatórios forem inválidos")
    void deveRejeitarMensalidadeInvalidaCom400() throws Exception {
        mockMvc.perform(post("/api/v1/mensalidades/criar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valorMensalidade\":-10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        verifyNoInteractions(criarMensalidadeUseCase);
    }

    @Test
    @DisplayName("POST /api/v1/pagamentos/registrar deve retornar 400 quando campos obrigatórios estiverem ausentes")
    void deveRejeitarPagamentoInvalidoNoCadastroCom400() throws Exception {
        mockMvc.perform(post("/api/v1/pagamentos/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        verifyNoInteractions(registrarPagamentoUseCase);
    }

    @Test
    @DisplayName("PATCH /api/v1/pagamentos/{id} deve aceitar atualização parcial e rejeitar valor negativo")
    void devePermitirAtualizacaoParcialERejeitarValorNegativo() throws Exception {
        UUID pagamentoId = UUID.randomUUID();
        UUID usuarioId = UUID.randomUUID();

        mockMvc.perform(patch("/api/v1/pagamentos/{id}", pagamentoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valorPagamento\":-5.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(atualizarPagamentoUseCase);

        PagamentoDTO dto = new PagamentoDTO(
                pagamentoId, usuarioId, LocalDate.of(2026, 4, 1), new BigDecimal("200.00"), "Combustível"
        );
        when(authenticationPort.getCurrentUserId()).thenReturn(usuarioId);
        when(atualizarPagamentoUseCase.atualizarPagamento(eq(pagamentoId), any(), eq(usuarioId))).thenReturn(dto);
        when(pagamentoMapper.toResponse(dto)).thenReturn(new PagamentoResponse(
                pagamentoId, LocalDate.of(2026, 4, 1), new BigDecimal("200.00"), "Combustível"
        ));

        mockMvc.perform(patch("/api/v1/pagamentos/{id}", pagamentoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Combustível\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Combustível"));
    }
}
