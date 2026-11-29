package com.safeway.financial.infrastructure.scheduler;

import com.safeway.financial.application.ports.output.AlunoGateway;
import com.safeway.financial.domain.repositories.MensalidadeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MensalidadeSchedulerTest {

    @Mock
    private MensalidadeRepository mensalidadeRepository;

    @Mock
    private AlunoGateway alunoGateway;

    @InjectMocks
    private MensalidadeScheduler scheduler;

    @Test
    @DisplayName("atualizarStatusMensalidades deve ser @Transactional e acionar atualização em lote")
    void deveSerTransacionalEAtualizarMensalidadesAtrasadas() throws NoSuchMethodException {
        Method method = MensalidadeScheduler.class.getMethod("atualizarStatusMensalidades");
        assertThat(method.isAnnotationPresent(Transactional.class)).isTrue();

        when(mensalidadeRepository.atualizarStatusParaAtrasado(any(LocalDate.class))).thenReturn(3);

        scheduler.atualizarStatusMensalidades();

        verify(mensalidadeRepository).atualizarStatusParaAtrasado(LocalDate.now());
    }
}
