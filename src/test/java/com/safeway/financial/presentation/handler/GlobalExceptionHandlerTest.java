package com.safeway.financial.presentation.handler;

import com.safeway.financial.domain.exceptions.AlunoNotFoundException;
import com.safeway.financial.domain.exceptions.MensalidadeNotFoundException;
import com.safeway.financial.domain.exceptions.MensalidadeWithFinalStatusException;
import com.safeway.financial.domain.exceptions.OperationNotAlloyedException;
import com.safeway.financial.domain.exceptions.PagamentoNotFoundException;
import com.safeway.financial.domain.exceptions.ValorDescontoNotValidException;
import com.safeway.financial.infrastructure.config.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("GET", "/api/v1/mensalidades");
        MDC.put(CorrelationIdFilter.CORRELATION_ID, "CORR123");
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    @DisplayName("Deve retornar 404 com correlationId para exceções NotFound")
    void deveRetornar404ParaNotFound() {
        ResponseEntity<ExceptionHandlerResponse> mensalidadeResp =
                handler.handleNotFound(new MensalidadeNotFoundException("Mensalidade não encontrada"), request);
        ResponseEntity<ExceptionHandlerResponse> pagamentoResp =
                handler.handleNotFound(new PagamentoNotFoundException("Pagamento não encontrado"), request);
        ResponseEntity<ExceptionHandlerResponse> alunoResp =
                handler.handleNotFound(new AlunoNotFoundException("Aluno não encontrado"), request);

        assertThat(mensalidadeResp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(mensalidadeResp.getBody()).isNotNull();
        assertThat(mensalidadeResp.getBody().token()).isEqualTo("CORR123");
        assertThat(mensalidadeResp.getBody().message()).isEqualTo("Mensalidade não encontrada");
        assertThat(mensalidadeResp.getBody().status()).isEqualTo(404);

        assertThat(pagamentoResp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(alunoResp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Deve retornar 403 para OperationNotAlloyedException")
    void deveRetornar403ParaOperacaoNaoPermitida() {
        ResponseEntity<ExceptionHandlerResponse> response =
                handler.handleForbidden(new OperationNotAlloyedException("Operação não permitida"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().token()).isEqualTo("CORR123");
        assertThat(response.getBody().message()).isEqualTo("Operação não permitida");
    }

    @Test
    @DisplayName("Deve retornar 422 para MensalidadeWithFinalStatusException")
    void deveRetornar422ParaStatusFinal() {
        ResponseEntity<ExceptionHandlerResponse> response =
                handler.handleFinalStatus(new MensalidadeWithFinalStatusException("Mensalidade já paga"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().token()).isEqualTo("CORR123");
        assertThat(response.getBody().message()).isEqualTo("Mensalidade já paga");
    }

    @Test
    @DisplayName("Deve retornar 400 para ValorDescontoNotValidException e IllegalArgumentException")
    void deveRetornar400ParaRequisicaoInvalida() {
        ResponseEntity<ExceptionHandlerResponse> descontoResp =
                handler.handleBadRequest(new ValorDescontoNotValidException("Desconto inválido"), request);
        ResponseEntity<ExceptionHandlerResponse> argResp =
                handler.handleBadRequest(new IllegalArgumentException("Parâmetro inválido"), request);

        assertThat(descontoResp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(descontoResp.getBody()).isNotNull();
        assertThat(descontoResp.getBody().message()).isEqualTo("Desconto inválido");
        assertThat(argResp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("Deve retornar 500 com mensagem genérica para exceções inesperadas")
    void deveRetornar500ComMensagemGenerica() {
        ResponseEntity<ExceptionHandlerResponse> response =
                handler.handleGlobalExceptions(new RuntimeException("Detalhes internos sensíveis"), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().token()).isEqualTo("CORR123");
        assertThat(response.getBody().message()).isEqualTo("Erro interno no servidor.");
        assertThat(response.getBody().status()).isEqualTo(500);
    }
}
