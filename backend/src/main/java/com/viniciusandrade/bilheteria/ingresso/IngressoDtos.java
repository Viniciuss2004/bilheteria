package com.viniciusandrade.bilheteria.ingresso;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class IngressoDtos {

    private IngressoDtos() {
    }

    public record NovaVenda(
            @NotBlank @Size(max = 40) String codigoLote,
            @NotBlank @Size(max = 150) String nome,
            @NotBlank @Email @Size(max = 150) String email) {
    }

    public record IngressoResposta(
            UUID codigo,
            String codigoLote,
            String nome,
            String email,
            LocalDateTime compradoEm) {

        static IngressoResposta de(Ingresso ingresso) {
            return new IngressoResposta(ingresso.getCodigo(), ingresso.getLote().getCodigo(),
                    ingresso.getNomeParticipante(), ingresso.getEmailParticipante(), ingresso.getCompradoEm());
        }
    }
}
