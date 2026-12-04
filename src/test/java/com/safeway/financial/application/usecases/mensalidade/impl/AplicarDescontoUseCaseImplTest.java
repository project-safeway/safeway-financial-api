package com.safeway.financial.application.usecases.mensalidade.impl;

import com.safeway.financial.application.dto.MensalidadeDTO;
import com.safeway.financial.application.ports.output.UsuarioGateway;
import com.safeway.financial.application.usecases.mensalidade.BuscarMensalidadePorIdUseCase;
import com.safeway.financial.domain.entities.Mensalidade;
import com.safeway.financial.domain.enums.StatusPagamento;
import com.safeway.financial.domain.exceptions.MensalidadeWithFinalStatusException;
import com.safeway.financial.domain.exceptions.OperationNotAllowedException;
import com.safeway.financial.domain.exceptions.ValorDescontoNotValidException;
import com.safeway.financial.domain.repositories.MensalidadeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AplicarDescontoUseCaseImplTest {

    @Mock
    private MensalidadeRepository mensalidadeRepository;

    @Mock
    private BuscarMensalidadePorIdUseCase buscarMensalidadePorIdUseCase;

    @Mock
    private UsuarioGateway usuarioGateway;

    @InjectMocks
    private AplicarDescontoUseCaseImpl aplicarDescontoUseCase;

    private UUID mensalidadeId;
    private UUID usuarioId;
    private UUID alunoId;

    @BeforeEach
    void setUp() {
        mensalidadeId = UUID.randomUUID();
        usuarioId = UUID.randomUUID();
        alunoId = UUID.randomUUID();
    }

    @Nested
    @DisplayName("Cenários de sucesso")
    class Sucesso {

        @Test
        @DisplayName("Deve aplicar desconto com sucesso")
        void deveAplicarDescontoComSucesso() {
            BigDecimal valorDesconto = new BigDecimal("50.00");
            MensalidadeDTO dto = criarMensalidadeDTO(new BigDecimal("500.00"), StatusPagamento.PENDENTE, null, null);
            Mensalidade mensalidade = criarMensalidade(new BigDecimal("500.00"), StatusPagamento.PENDENTE, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);
            when(mensalidadeRepository.salvar(any(Mensalidade.class))).thenReturn(mensalidade);

            MensalidadeDTO resultado = aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, valorDesconto, usuarioId);

            assertThat(resultado).isNotNull();
            assertThat(resultado.valorMensalidade()).isEqualByComparingTo(new BigDecimal("450.00"));
            verify(mensalidadeRepository).salvar(any(Mensalidade.class));
        }

        @Test
        @DisplayName("Deve aplicar desconto com precisão decimal exata sem erro de ponto flutuante")
        void deveAplicarDescontoComPrecisaoDecimalExata() {
            BigDecimal valorDesconto = new BigDecimal("0.05");
            MensalidadeDTO dto = criarMensalidadeDTO(new BigDecimal("100.10"), StatusPagamento.PENDENTE, null, null);
            Mensalidade mensalidade = criarMensalidade(new BigDecimal("100.10"), StatusPagamento.PENDENTE, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);
            when(mensalidadeRepository.salvar(any(Mensalidade.class))).thenReturn(mensalidade);

            MensalidadeDTO resultado = aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, valorDesconto, usuarioId);

            assertThat(resultado.valorMensalidade()).isEqualTo(new BigDecimal("100.05"));
            verify(mensalidadeRepository).salvar(any(Mensalidade.class));
        }

        @Test
        @DisplayName("Deve aplicar desconto com sucesso em mensalidade atrasada")
        void deveAplicarDescontoEmMensalidadeAtrasada() {
            BigDecimal valorDesconto = new BigDecimal("50.00");
            MensalidadeDTO dto = criarMensalidadeDTO(new BigDecimal("500.00"), StatusPagamento.ATRASADO, null, null);
            Mensalidade mensalidade = criarMensalidade(new BigDecimal("500.00"), StatusPagamento.ATRASADO, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);
            when(mensalidadeRepository.salvar(any(Mensalidade.class))).thenReturn(mensalidade);

            MensalidadeDTO resultado = aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, valorDesconto, usuarioId);

            assertThat(resultado).isNotNull();
            assertThat(resultado.valorMensalidade()).isEqualByComparingTo(new BigDecimal("450.00"));
            verify(mensalidadeRepository).salvar(any(Mensalidade.class));
        }
    }

    @Nested
    @DisplayName("Cenários de falha")
    class Falha {

        @Test
        @DisplayName("Deve lançar exceção quando usuário está inativo")
        void deveLancarExcecaoQuandoUsuarioInativo() {
            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(false);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, new BigDecimal("50.00"), usuarioId))
                    .isInstanceOf(OperationNotAllowedException.class)
                    .hasMessageContaining("Usuário inativo");

            verify(mensalidadeRepository, never()).salvar(any());
        }

        @Test
        @DisplayName("Deve lançar exceção quando valor do desconto é null")
        void deveLancarExcecaoQuandoValorDescontoNull() {
            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, null, usuarioId))
                    .isInstanceOf(ValorDescontoNotValidException.class)
                    .hasMessageContaining("maior que zero");

            verify(mensalidadeRepository, never()).salvar(any());
        }

        @Test
        @DisplayName("Deve lançar exceção quando valor do desconto é zero")
        void deveLancarExcecaoQuandoValorDescontoZero() {
            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, BigDecimal.ZERO, usuarioId))
                    .isInstanceOf(ValorDescontoNotValidException.class)
                    .hasMessageContaining("maior que zero");
        }

        @Test
        @DisplayName("Deve lançar exceção quando valor do desconto é negativo")
        void deveLancarExcecaoQuandoValorDescontoNegativo() {
            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, new BigDecimal("-10.00"), usuarioId))
                    .isInstanceOf(ValorDescontoNotValidException.class)
                    .hasMessageContaining("maior que zero");
        }

        @Test
        @DisplayName("Deve lançar exceção quando valor do desconto é maior ou igual ao valor da mensalidade")
        void deveLancarExcecaoQuandoDescontoMaiorOuIgualAoValor() {
            BigDecimal valorDesconto = new BigDecimal("500.00");
            MensalidadeDTO dto = criarMensalidadeDTO(new BigDecimal("500.00"), StatusPagamento.PENDENTE, null, null);
            Mensalidade mensalidade = criarMensalidade(new BigDecimal("500.00"), StatusPagamento.PENDENTE, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, valorDesconto, usuarioId))
                    .isInstanceOf(ValorDescontoNotValidException.class)
                    .hasMessageContaining("maior ou igual ao valor da mensalidade");

            verify(mensalidadeRepository, never()).salvar(any());
        }

        @Test
        @DisplayName("Deve lançar exceção quando valor do desconto é maior que o valor da mensalidade")
        void deveLancarExcecaoQuandoDescontoMaiorQueValor() {
            BigDecimal valorDesconto = new BigDecimal("600.00");
            MensalidadeDTO dto = criarMensalidadeDTO(new BigDecimal("500.00"), StatusPagamento.PENDENTE, null, null);
            Mensalidade mensalidade = criarMensalidade(new BigDecimal("500.00"), StatusPagamento.PENDENTE, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, valorDesconto, usuarioId))
                    .isInstanceOf(ValorDescontoNotValidException.class);
        }

        @Test
        @DisplayName("Deve lançar exceção quando mensalidade já está paga")
        void deveLancarExcecaoQuandoMensalidadeJaPaga() {
            MensalidadeDTO dto = criarMensalidadeDTO(new BigDecimal("500.00"), StatusPagamento.PAGO, new BigDecimal("500.00"), LocalDate.now());
            Mensalidade mensalidade = criarMensalidade(new BigDecimal("500.00"), StatusPagamento.PAGO, new BigDecimal("500.00"), LocalDate.now());

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, new BigDecimal("50.00"), usuarioId))
                    .isInstanceOf(MensalidadeWithFinalStatusException.class)
                    .hasMessageContaining("paga");

            verify(mensalidadeRepository, never()).salvar(any());
        }

        @Test
        @DisplayName("Deve lançar exceção quando mensalidade já está cancelada")
        void deveLancarExcecaoQuandoMensalidadeCancelada() {
            MensalidadeDTO dto = criarMensalidadeDTO(new BigDecimal("500.00"), StatusPagamento.CANCELADO, null, null);
            Mensalidade mensalidade = criarMensalidade(new BigDecimal("500.00"), StatusPagamento.CANCELADO, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);

            assertThatThrownBy(() -> aplicarDescontoUseCase.aplicarDesconto(mensalidadeId, new BigDecimal("50.00"), usuarioId))
                    .isInstanceOf(MensalidadeWithFinalStatusException.class)
                    .hasMessageContaining("cancelada");

            verify(mensalidadeRepository, never()).salvar(any());
        }
    }

    private MensalidadeDTO criarMensalidadeDTO(BigDecimal valor, StatusPagamento status, BigDecimal valorPago, LocalDate dataPagamento) {
        return new MensalidadeDTO(
                mensalidadeId, alunoId, "João Silva", valor,
                LocalDate.now().plusDays(30), status, valorPago, dataPagamento
        );
    }

    private Mensalidade criarMensalidade(BigDecimal valor, StatusPagamento status, BigDecimal valorPago, LocalDate dataPagamento) {
        return new Mensalidade(
                mensalidadeId, alunoId, "João Silva", LocalDate.now().plusDays(30),
                valor, status, dataPagamento, valorPago
        );
    }
}

