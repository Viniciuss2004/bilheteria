package com.viniciusandrade.bilheteria.seguranca;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Quantas senhas erradas são aceitas por janela de tempo antes de bloquear o login. */
@ConfigurationProperties("app.login")
public record LoginProperties(int maxTentativas, Duration janela) {

    public LoginProperties {
        if (maxTentativas <= 0) {
            maxTentativas = 5;
        }
        if (janela == null) {
            janela = Duration.ofMinutes(15);
        }
    }
}
