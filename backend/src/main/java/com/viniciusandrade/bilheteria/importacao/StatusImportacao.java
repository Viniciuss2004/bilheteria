package com.viniciusandrade.bilheteria.importacao;

public enum StatusImportacao {
    PENDENTE,
    PROCESSANDO,
    CONCLUIDA,
    FALHOU;

    /** Só dá para mandar de novo para a fila o que falhou ou nunca saiu de PENDENTE. */
    public boolean podeReprocessar() {
        return this == FALHOU || this == PENDENTE;
    }
}
