package com.viniciusandrade.bilheteria.seguranca;

import java.time.Duration;

/** Excesso de senhas erradas. Vira 429 Too Many Requests com o cabeçalho Retry-After. */
public class LoginBloqueadoException extends RuntimeException {

    private final Duration espera;

    public LoginBloqueadoException(Duration espera) {
        super("Muitas tentativas de login. Tente de novo em alguns minutos.");
        this.espera = espera;
    }

    public long segundosDeEspera() {
        return Math.max(1, espera.toSeconds());
    }
}
