package com.viniciusandrade.bilheteria.comum;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * O "agora" vem de um Clock injetado, e não de LocalDateTime.now() solto no código.
 * Assim o fuso não depende do servidor e os testes podem fixar a hora.
 */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock(@Value("${app.fuso-horario}") String fuso) {
        return Clock.system(ZoneId.of(fuso));
    }
}
