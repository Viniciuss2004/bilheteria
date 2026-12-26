package com.viniciusandrade.bilheteria.seguranca;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration validade) {

    public JwtProperties {
        // HS256 exige chave de pelo menos 256 bits. Melhor não subir do que subir com chave fraca.
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET precisa ter pelo menos 32 bytes");
        }
        if (validade == null) {
            validade = Duration.ofHours(2);
        }
    }
}
