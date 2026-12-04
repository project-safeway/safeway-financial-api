package com.safeway.financial.infrastructure.http.adapters;

import com.safeway.financial.application.ports.output.UsuarioGateway;
import com.safeway.financial.infrastructure.http.clients.UsuarioClient;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class UsuarioGatewayAdapter implements UsuarioGateway {

    private static final int MAX_CACHE_ENTRIES = 10_000;

    private final UsuarioClient usuarioClient;
    private final long cacheTtlSeconds;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, CachedStatus> statusCache = new ConcurrentHashMap<>();

    @Autowired
    public UsuarioGatewayAdapter(
            UsuarioClient usuarioClient,
            @Value("${safeway.core.usuario-cache-ttl-seconds:60}") long cacheTtlSeconds) {
        this(usuarioClient, cacheTtlSeconds, Clock.systemUTC());
    }

    UsuarioGatewayAdapter(UsuarioClient usuarioClient, long cacheTtlSeconds, Clock clock) {
        this.usuarioClient = usuarioClient;
        this.cacheTtlSeconds = cacheTtlSeconds;
        this.clock = clock;
    }

    @Override
    public Optional<UsuarioData> buscarPorId(UUID id) {
        try {
            log.debug("Buscando dados do usuário {} no serviço principal", id);

            UsuarioClient.UsuarioResponse response = usuarioClient.buscarUsuario(id);

            UsuarioData usuarioData = new UsuarioData(
                    response.id(),
                    response.nome(),
                    response.email(),
                    response.ativo()
            );

            return Optional.of(usuarioData);
        } catch (FeignException.NotFound ex) {
            log.warn("Usuário {} não encontrado no serviço principal", id);
            return Optional.empty();
        } catch (Exception ex) {
            log.error("Erro ao buscar usuário {} no serviço principal", id, ex);
            throw new RuntimeException("Erro ao comunicar com o serviço principal", ex);
        }
    }

    @Override
    public boolean estaAtivo(UUID id) {
        if (cacheTtlSeconds <= 0) {
            return buscarPorId(id).map(UsuarioData::ativo).orElse(false);
        }

        Instant now = clock.instant();
        CachedStatus cached = statusCache.get(id);
        if (cached != null && now.isBefore(cached.expiresAt())) {
            log.debug("Usando cache de status ativo para o usuário {}", id);
            return cached.ativo();
        }

        boolean ativo = buscarPorId(id).map(UsuarioData::ativo).orElse(false);

        if (statusCache.size() >= MAX_CACHE_ENTRIES) {
            statusCache.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().expiresAt()));
            if (statusCache.size() >= MAX_CACHE_ENTRIES) {
                statusCache.clear();
            }
        }
        statusCache.put(id, new CachedStatus(ativo, now.plusSeconds(cacheTtlSeconds)));
        return ativo;
    }

    private record CachedStatus(boolean ativo, Instant expiresAt) {
    }
}

