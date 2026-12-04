package com.safeway.financial.application.usecases.mensalidade.impl;

import com.safeway.financial.application.dto.MensalidadeDTO;
import com.safeway.financial.application.ports.output.UsuarioGateway;
import com.safeway.financial.application.usecases.mensalidade.BuscarMensalidadePorIdUseCase;
import com.safeway.financial.domain.entities.Mensalidade;
import com.safeway.financial.domain.enums.StatusPagamento;
import com.safeway.financial.domain.exceptions.MensalidadeWithFinalStatusException;
import com.safeway.financial.domain.exceptions.OperationNotAllowedException;
import com.safeway.financial.domain.repositories.MensalidadeRepository;
import com.safeway.financial.infrastructure.http.adapters.AlunoGatewayAdapter;
import com.safeway.financial.infrastructure.http.clients.AlunoClient;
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
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PagarMensalidadeUseCaseImplTest {

    @Test
    void devePagarUsandoConsultaRealEContratoDoMotoristaSemUsuarioAninhado() {
        AlunoClient client = mock(AlunoClient.class);
        when(client.buscarAluno(alunoId)).thenReturn(new AlunoClient.AlunoResponse(
                alunoId, "Aluno", new BigDecimal("500.00"), 15, true, UUID.randomUUID(), usuarioId));
        when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
        Mensalidade mensalidade = new Mensalidade(
                mensalidadeId, alunoId, usuarioId, "Aluno", LocalDate.now().plusDays(30),
                new BigDecimal("500.00"), StatusPagamento.PENDENTE, null, null);
        when(mensalidadeRepository.buscarPorId(mensalidadeId)).thenReturn(Optional.of(mensalidade));
        BuscarMensalidadePorIdUseCase consulta = new BuscarMensalidadePorIdUseCaseImpl(
                mensalidadeRepository, new AlunoGatewayAdapter(client), usuarioGateway);
        PagarMensalidadeUseCaseImpl pagamento = new PagarMensalidadeUseCaseImpl(
                mensalidadeRepository, usuarioGateway, consulta);

        MensalidadeDTO resultado = pagamento.registrarPagamento(mensalidadeId, usuarioId);

        assertThat(resultado.status()).isEqualTo(StatusPagamento.PAGO);
        assertThat(resultado.valorPago()).isEqualByComparingTo(new BigDecimal("500.00"));
        verify(mensalidadeRepository).salvar(argThat(salva ->
                usuarioId.equals(salva.getUsuarioId())
                        && salva.getStatus() == StatusPagamento.PAGO
                        && LocalDate.now().equals(salva.getDataPagamento())));
    }

    @Mock
    private MensalidadeRepository mensalidadeRepository;

    @Mock
    private BuscarMensalidadePorIdUseCase buscarMensalidadePorIdUseCase;

    @Mock
    private UsuarioGateway usuarioGateway;

    @InjectMocks
    private PagarMensalidadeUseCaseImpl pagarMensalidadeUseCase;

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
        @DisplayName("Deve registrar pagamento de mensalidade pendente com sucesso")
        void deveRegistrarPagamentoPendenteComSucesso() {
            MensalidadeDTO dto = criarMensalidadeDTO(StatusPagamento.PENDENTE, null, null);
            Mensalidade mensalidade = criarMensalidade(StatusPagamento.PENDENTE, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);
            when(mensalidadeRepository.salvar(any(Mensalidade.class))).thenReturn(mensalidade);

            MensalidadeDTO resultado = pagarMensalidadeUseCase.registrarPagamento(mensalidadeId, usuarioId);

            assertThat(resultado).isNotNull();
            assertThat(resultado.status()).isEqualTo(StatusPagamento.PAGO);
            assertThat(resultado.valorPago()).isEqualByComparingTo(new BigDecimal("500.00"));
            assertThat(resultado.dataPagamento()).isEqualTo(LocalDate.now());
            verify(mensalidadeRepository).salvar(any(Mensalidade.class));
        }

        @Test
        @DisplayName("Deve registrar pagamento de mensalidade atrasada com sucesso")
        void deveRegistrarPagamentoAtrasadaComSucesso() {
            MensalidadeDTO dto = criarMensalidadeDTO(StatusPagamento.ATRASADO, null, null);
            Mensalidade mensalidade = criarMensalidade(StatusPagamento.ATRASADO, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);
            when(mensalidadeRepository.salvar(any(Mensalidade.class))).thenReturn(mensalidade);

            MensalidadeDTO resultado = pagarMensalidadeUseCase.registrarPagamento(mensalidadeId, usuarioId);

            assertThat(resultado).isNotNull();
            assertThat(resultado.status()).isEqualTo(StatusPagamento.PAGO);
            assertThat(resultado.dataPagamento()).isNotNull();
        }
    }

    @Nested
    @DisplayName("Cenários de falha")
    class Falha {

        @Test
        @DisplayName("Deve lançar exceção quando usuário está inativo")
        void deveLancarExcecaoQuandoUsuarioInativo() {
            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(false);

            assertThatThrownBy(() -> pagarMensalidadeUseCase.registrarPagamento(mensalidadeId, usuarioId))
                    .isInstanceOf(OperationNotAllowedException.class)
                    .hasMessageContaining("Usuário inativo");

            verify(mensalidadeRepository, never()).salvar(any());
        }

        @Test
        @DisplayName("Deve lançar exceção quando mensalidade já está paga")
        void deveLancarExcecaoQuandoMensalidadeJaPaga() {
            MensalidadeDTO dto = criarMensalidadeDTO(StatusPagamento.PAGO, new BigDecimal("500.00"), LocalDate.now());
            Mensalidade mensalidade = criarMensalidade(StatusPagamento.PAGO, new BigDecimal("500.00"), LocalDate.now());

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);

            assertThatThrownBy(() -> pagarMensalidadeUseCase.registrarPagamento(mensalidadeId, usuarioId))
                    .isInstanceOf(MensalidadeWithFinalStatusException.class)
                    .hasMessageContaining("já se encontra paga");

            verify(mensalidadeRepository, never()).salvar(any());
        }

        @Test
        @DisplayName("Deve lançar exceção quando mensalidade possui data de pagamento mas status diferente")
        void deveLancarExcecaoQuandoMensalidadePossuiDataPagamento() {
            MensalidadeDTO dto = criarMensalidadeDTO(StatusPagamento.PENDENTE, null, LocalDate.now());
            Mensalidade mensalidade = criarMensalidade(StatusPagamento.PENDENTE, null, LocalDate.now());

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);

            assertThatThrownBy(() -> pagarMensalidadeUseCase.registrarPagamento(mensalidadeId, usuarioId))
                    .isInstanceOf(MensalidadeWithFinalStatusException.class);
        }

        @Test
        @DisplayName("Deve lançar exceção quando mensalidade já está cancelada")
        void deveLancarExcecaoQuandoMensalidadeJaCancelada() {
            MensalidadeDTO dto = criarMensalidadeDTO(StatusPagamento.CANCELADO, null, null);
            Mensalidade mensalidade = criarMensalidade(StatusPagamento.CANCELADO, null, null);

            when(usuarioGateway.estaAtivo(usuarioId)).thenReturn(true);
            when(buscarMensalidadePorIdUseCase.buscarMensalidadePorId(mensalidadeId, usuarioId)).thenReturn(dto);
            when(buscarMensalidadePorIdUseCase.converterParaDomain(dto, usuarioId)).thenReturn(mensalidade);

            assertThatThrownBy(() -> pagarMensalidadeUseCase.registrarPagamento(mensalidadeId, usuarioId))
                    .isInstanceOf(MensalidadeWithFinalStatusException.class)
                    .hasMessageContaining("já cancelada");
        }
    }

    private MensalidadeDTO criarMensalidadeDTO(StatusPagamento status, BigDecimal valorPago, LocalDate dataPagamento) {
        return new MensalidadeDTO(
                mensalidadeId, alunoId, "João Silva", new BigDecimal("500.00"),
                LocalDate.now().plusDays(30), status, valorPago, dataPagamento
        );
    }

    private Mensalidade criarMensalidade(StatusPagamento status, BigDecimal valorPago, LocalDate dataPagamento) {
        return new Mensalidade(
                mensalidadeId, alunoId, "João Silva", LocalDate.now().plusDays(30),
                new BigDecimal("500.00"), status, dataPagamento, valorPago
        );
    }
}
