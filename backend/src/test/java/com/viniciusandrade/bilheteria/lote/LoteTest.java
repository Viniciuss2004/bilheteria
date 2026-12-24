package com.viniciusandrade.bilheteria.lote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.viniciusandrade.bilheteria.comum.RegraNegocioException;

/** Teste de unidade: sem Spring e sem banco, roda em milissegundos. */
class LoteTest {

    private static final LocalDateTime FIM = LocalDateTime.of(2027, 3, 10, 23, 59);

    @Test
    void reservaDiminuiAQuantidadeDisponivel() {
        var lote = new Lote(null, "ROCK-1", FIM, 2);

        lote.reservarUm(FIM.minusDays(1));

        assertThat(lote.getQuantidadeDisponivel()).isEqualTo(1);
        assertThat(lote.getQuantidadeTotal()).isEqualTo(2);
    }

    @Test
    void permiteVendaNoUltimoInstanteDoPrazo() {
        var lote = new Lote(null, "ROCK-1", FIM, 1);

        lote.reservarUm(FIM);

        assertThat(lote.getQuantidadeDisponivel()).isZero();
    }

    @Test
    void bloqueiaVendaDepoisDoPrazo() {
        var lote = new Lote(null, "ROCK-1", FIM, 10);

        assertThatThrownBy(() -> lote.reservarUm(FIM.plusMinutes(1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("encerraram");
    }

    @Test
    void bloqueiaVendaDeLoteEsgotado() {
        var lote = new Lote(null, "ROCK-1", FIM, 1);
        lote.reservarUm(FIM.minusDays(1));

        assertThatThrownBy(() -> lote.reservarUm(FIM.minusDays(1)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("esgotado");
        assertThat(lote.getQuantidadeDisponivel()).isZero();
    }

    @Test
    void recusaQuantidadeZero() {
        assertThatThrownBy(() -> new Lote(null, "ROCK-1", FIM, 0))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void informaASituacaoDoLote() {
        var lote = new Lote(null, "ROCK-1", FIM, 1);

        assertThat(lote.situacao(FIM.minusDays(1))).isEqualTo(Lote.Situacao.A_VENDA);
        assertThat(lote.situacao(FIM.plusSeconds(1))).isEqualTo(Lote.Situacao.ENCERRADO);

        lote.reservarUm(FIM.minusDays(1));
        assertThat(lote.situacao(FIM.minusDays(1))).isEqualTo(Lote.Situacao.ESGOTADO);
    }
}
