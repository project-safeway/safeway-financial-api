package com.safeway.financial.infrastructure.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigTest {

    @Test
    @DisplayName("Deve falhar no startup quando chaves RSA não estão configuradas e efêmeras não estão permitidas")
    void deveFalharQuandoChavesNaoConfiguradas() {
        SecurityConfig config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "publicKey", "");
        ReflectionTestUtils.setField(config, "privateKey", "");
        ReflectionTestUtils.setField(config, "allowEphemeralKeys", false);

        assertThatThrownBy(config::rsaKeyPair)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("não configuradas");
    }

    @Test
    @DisplayName("Deve falhar no startup quando arquivos de chave configurados não existem")
    void deveFalharQuandoArquivosNaoExistem() {
        SecurityConfig config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "publicKey", "classpath:keys/inexistente_pub.key");
        ReflectionTestUtils.setField(config, "privateKey", "classpath:keys/inexistente_pri.key");
        ReflectionTestUtils.setField(config, "allowEphemeralKeys", true);

        assertThatThrownBy(config::rsaKeyPair)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Falha ao carregar chaves RSA JWT");
    }

    @Test
    @DisplayName("Deve gerar par efêmero apenas quando explicitamente permitido e sem chaves configuradas")
    void deveGerarParEfemeroQuandoPermitido() {
        SecurityConfig config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "publicKey", "");
        ReflectionTestUtils.setField(config, "privateKey", "");
        ReflectionTestUtils.setField(config, "allowEphemeralKeys", true);

        KeyPair keyPair = config.rsaKeyPair();

        assertThat(keyPair).isNotNull();
        assertThat(keyPair.getPublic()).isNotNull();
        assertThat(keyPair.getPrivate()).isNotNull();
    }

    @Test
    @DisplayName("Deve carregar chaves RSA válidas a partir de arquivos PEM")
    void deveCarregarChavesValidasDeArquivo(@TempDir Path tempDir) throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair generated = kpg.generateKeyPair();

        Path pubFile = tempDir.resolve("pub.key");
        Path priFile = tempDir.resolve("pri.key");

        Files.writeString(pubFile, toPem("PUBLIC KEY", generated.getPublic().getEncoded()));
        Files.writeString(priFile, toPem("PRIVATE KEY", generated.getPrivate().getEncoded()));

        SecurityConfig config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "publicKey", pubFile.toString());
        ReflectionTestUtils.setField(config, "privateKey", priFile.toString());
        ReflectionTestUtils.setField(config, "allowEphemeralKeys", false);

        KeyPair loaded = config.rsaKeyPair();

        assertThat(loaded.getPublic()).isEqualTo(generated.getPublic());
        assertThat(loaded.getPrivate()).isEqualTo(generated.getPrivate());
    }

    private String toPem(String type, byte[] encoded) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(encoded);
        return "-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----\n";
    }
}
