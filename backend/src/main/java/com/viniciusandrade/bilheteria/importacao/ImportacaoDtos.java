package com.viniciusandrade.bilheteria.importacao;

import java.time.LocalDateTime;
import java.util.List;

public final class ImportacaoDtos {

    private ImportacaoDtos() {
    }

    public record ErroLinha(int linha, String mensagem) {

        static ErroLinha de(ImportacaoLinha linha) {
            return new ErroLinha(linha.getNumero(), linha.getMensagem());
        }
    }

    /** Totais contam só as linhas já processadas: durante o PROCESSANDO eles vão subindo. */
    public record ImportacaoResposta(Long id, String nomeArquivo, StatusImportacao status, LocalDateTime criadoEm,
            long sucessos, long falhas, List<ErroLinha> erros) {
    }
}
