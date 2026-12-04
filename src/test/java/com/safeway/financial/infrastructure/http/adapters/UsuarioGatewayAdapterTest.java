package com.safeway.financial.infrastructure.http.adapters;

import com.safeway.financial.infrastructure.http.clients.UsuarioClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioGatewayAdapterTest {

    @Mock
    private UsuarioClient usuarioClient;

    @Test
    @DisplayName("Deve reutilizar cache dentro do TTL e recarregar após expirar")
    void deveUsarCacheDentroDoTtlERecarregarAposExpirar() {
        UUID userId = UUID.randomUUID();
        AtomicReference<Instant> current = new AtomicReference<>(Instant.parse("2026-11-29T12:00:00Z"));
        Clock clock = new MutableClock(current);

        UsuarioGatewayAdapter adapter = new UsuarioGatewayAdapter(usuarioClient, 60, clock);
        when(usuarioClient.buscarUsuario(userId))
                .thenReturn(new UsuarioClient.UsuarioResponse(userId, "Carlos", "carlos@test.com", true))
                .thenReturn(new UsuarioClient.UsuarioResponse(userId, "Carlos", "carlos@test.com", false));

        assertThat(adapter.estaAtivo(userId)).isTrue();
        current.set(current.get().plusSeconds(30));
        assertThat(adapter.estaAtivo(userId)).isTrue();
        verify(usuarioClient, times(1)).buscarUsuario(userId);

        current.set(current.get().plusSeconds(31));
        assertThat(adapter.estaAtivo(userId)).isFalse();
        verify(usuarioClient, times(2)).buscarUsuario(userId);
    }

    @Test
    @DisplayName("Não deve usar cache quando TTL configurado é zero")
    void naoDeveUsarCacheQuandoTtlZero() {
        UUID userId = UUID.randomUUID();
        UsuarioGatewayAdapter adapter = new UsuarioGatewayAdapter(usuarioClient, 0, Clock.systemUTC());
        when(usuarioClient.buscarUsuario(userId))
                .thenReturn(new UsuarioClient.UsuarioResponse(userId, "Carlos", "carlos@test.com", true));

        assertThat(adapter.estaAtivo(userId)).isTrue();
        assertThat(adapter.estaAtivo(userId)).isTrue();
        verify(usuarioClient, times(2)).buscarUsuario(userId);
    }

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> current;

        private MutableClock(AtomicReference<Instant> current) {
            this.current = current;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }
}
