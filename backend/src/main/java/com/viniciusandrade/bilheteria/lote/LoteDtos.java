package com.viniciusandrade.bilheteria.lote;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class LoteDtos {

    private LoteDtos() {
    }

    public record NovoLote(
            @NotBlank @Size(max = 40)
            @Pattern(regexp = "[A-Za-z0-9-]+", message = "use apenas letras, números e hífen")
            String codigo,
            @NotNull @Future LocalDateTime fimVendas,
            @NotNull @Positive Integer quantidade) {
    }

    public record LoteResposta(
            String codigo,
            Long eventoId,
            LocalDateTime fimVendas,
            int quantidadeTotal,
            int quantidadeDisponivel,
            Lote.Situacao situacao) {

        static LoteResposta de(Lote lote, LocalDateTime agora) {
            return new LoteResposta(lote.getCodigo(), lote.getEvento().getId(), lote.getFimVendas(),
                    lote.getQuantidadeTotal(), lote.getQuantidadeDisponivel(), lote.situacao(agora));
        }
    }
}
