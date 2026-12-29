package com.viniciusandrade.bilheteria.importacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.viniciusandrade.bilheteria.comum.RegraNegocioException;
import com.viniciusandrade.bilheteria.importacao.LeitorCsv.LinhaCsv;

class LeitorCsvTest {

    private final LeitorCsv leitor = new LeitorCsv();

    @Test
    void leLinhasComPontoEVirgulaENumeraAPartirDoCabecalho() {
        var linhas = ler("""
                lote;nome;email
                ROCK-1; Ana Souza ;ana@exemplo.dev
                ROCK-1;"Lima; Bruno";bruno@exemplo.dev
                """);

        assertThat(linhas).containsExactly(
                new LinhaCsv(2, List.of("ROCK-1", "Ana Souza", "ana@exemplo.dev")),
                new LinhaCsv(3, List.of("ROCK-1", "Lima; Bruno", "bruno@exemplo.dev")));
    }

    @Test
    void aceitaBomDoExcelECabecalhoEmMaiusculas() {
        var linhas = ler("\uFEFFLOTE;Nome;EMAIL\nROCK-1;Ana;ana@exemplo.dev\n");

        assertThat(linhas).hasSize(1);
    }

    @Test
    void mantemLinhaComColunasAMaisParaVirarErroDeLinha() {
        var linhas = ler("lote;nome;email\nROCK-1;Ana;ana@exemplo.dev;extra\n");

        assertThat(linhas.getFirst().valores()).hasSize(4);
    }

    @Test
    void recusaCabecalhoErrado() {
        assertThatThrownBy(() -> ler("codigo;nome;email\nROCK-1;Ana;ana@exemplo.dev\n"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Cabeçalho esperado");
    }

    @Test
    void recusaArquivoVazioOuSoComCabecalho() {
        assertThatThrownBy(() -> ler("")).hasMessageContaining("vazio");
        assertThatThrownBy(() -> ler("lote;nome;email\n")).hasMessageContaining("só tem o cabeçalho");
    }

    @Test
    void recusaAspasSemFechar() {
        assertThatThrownBy(() -> ler("lote;nome;email\nROCK-1;\"Ana;ana@exemplo.dev\n"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("CSV inválido");
    }

    private List<LinhaCsv> ler(String texto) {
        return leitor.ler(texto.getBytes(StandardCharsets.UTF_8));
    }
}
