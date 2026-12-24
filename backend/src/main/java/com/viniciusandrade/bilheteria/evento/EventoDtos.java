package com.viniciusandrade.bilheteria.evento;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Os DTOs são records: imutáveis e sem código repetitivo. A entidade nunca sai pela API. */
public final class EventoDtos {

    private EventoDtos() {
    }

    public record NovoEvento(
            @NotBlank @Size(max = 150) String nome,
            @NotBlank @Size(max = 150) String local,
            @NotNull @Future LocalDateTime dataHora) {
    }

    public record EventoResposta(Long id, String nome, String local, LocalDateTime dataHora) {

        static EventoResposta de(Evento evento) {
            return new EventoResposta(evento.getId(), evento.getNome(), evento.getLocal(), evento.getDataHora());
        }
    }
}
