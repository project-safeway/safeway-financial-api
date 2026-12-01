package com.safeway.financial.infrastructure.config;

import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.List;

@Slf4j
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${jwt.public.key:}")
    private String publicKey;

    @Value("${jwt.private.key:}")
    private String privateKey;

    @Value("${jwt.allow-ephemeral-keys:false}")
    private boolean allowEphemeralKeys;

    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleEnabled;

    @Value("${safeway.docs.public:false}")
    private boolean publicDocsEnabled;

    @Value("${safeway.cors.allowed-origins:"
            + "http://localhost:5173,http://localhost:4173,http://localhost:3000,"
            + "http://localhost:8081,http://localhost:8082,http://localhost:8083,http://localhost:19006,"
            + "http://127.0.0.1:8081,http://127.0.0.1:8082,http://127.0.0.1:19006}")
    private List<String> allowedOrigins;

    @Bean
    public KeyPair rsaKeyPair() {
        boolean hasPublicKey = publicKey != null && !publicKey.isBlank();
        boolean hasPrivateKey = privateKey != null && !privateKey.isBlank();

        if (hasPublicKey && hasPrivateKey) {
            try (InputStream pubStream = loadInputStream(publicKey);
                    InputStream priStream = loadInputStream(privateKey)) {
                RSAPublicKey pub = RsaKeyConverters.x509().convert(pubStream);
                RSAPrivateKey pri = RsaKeyConverters.pkcs8().convert(priStream);
                if (pub == null || pri == null) {
                    throw new IllegalStateException("Chaves RSA JWT inválidas (resultado nulo após leitura PEM).");
                }
                return new KeyPair(pub, pri);
            } catch (Exception e) {
                throw new IllegalStateException(
                        "Falha ao carregar chaves RSA JWT de '" + publicKey + "' / '" + privateKey + "'.", e);
            }
        }

        if (!allowEphemeralKeys) {
            throw new IllegalStateException(
                    "Chaves RSA JWT não configuradas (jwt.public.key e jwt.private.key são obrigatórias).");
        }

        log.warn("Chaves RSA JWT não configuradas e jwt.allow-ephemeral-keys=true. Gerando par efêmero em memória.");
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
            kpg.initialize(2048);
            return kpg.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Falha ao gerar par de chaves RSA", e);
        }
    }

    private InputStream loadInputStream(String location) throws IOException {
        if (location.startsWith("classpath:")) {
            String path = location.substring("classpath:".length());
            return new ClassPathResource(path).getInputStream();
        }
        return new FileInputStream(location);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> {
                    if (h2ConsoleEnabled) {
                        auth.requestMatchers("/h2-console/**").permitAll();
                    } else {
                        auth.requestMatchers("/h2-console/**").denyAll();
                    }

                    if (publicDocsEnabled) {
                        auth.requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll();
                    } else {
                        auth.requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs.yaml").authenticated();
                    }

                    auth.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
                    auth.anyRequest().authenticated();
                })
                .csrf(AbstractHttpConfigurer::disable)
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        return request -> {
            var cors = new CorsConfiguration();
            cors.setAllowedOrigins(allowedOrigins);
            cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
            cors.setAllowedHeaders(List.of("*"));
            cors.setExposedHeaders(List.of("Authorization"));
            cors.setAllowCredentials(true);
            cors.setMaxAge(3600L);
            return cors;
        };
    }

    @Bean
    public JwtDecoder jwtDecoder(KeyPair keyPair) {
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        return NimbusJwtDecoder.withPublicKey(publicKey).build();
    }

    @Bean
    public JwtEncoder jwtEncoder(KeyPair keyPair) {
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
        JWK jwk = new RSAKey.Builder(publicKey).privateKey(privateKey).build();
        var jwks = new ImmutableJWKSet<>(new JWKSet(jwk));
        return new NimbusJwtEncoder(jwks);
    }

}
