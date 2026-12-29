package com.viniciusandrade.bilheteria.importacao;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Resultado de uma linha do CSV. Existir o registro significa que a linha já foi processada. */
@Entity
public class ImportacaoLinha {

    static final int TAMANHO_MENSAGEM = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long importacaoId;
    private int numero;
    private boolean sucesso;
    private String mensagem;

    /** Exigido pelo JPA. */
    protected ImportacaoLinha() {
    }

    public ImportacaoLinha(Long importacaoId, int numero, boolean sucesso, String mensagem) {
        this.importacaoId = importacaoId;
        this.numero = numero;
        this.sucesso = sucesso;
        this.mensagem = mensagem == null || mensagem.length() <= TAMANHO_MENSAGEM
                ? mensagem
                : mensagem.substring(0, TAMANHO_MENSAGEM);
    }

    public Long getImportacaoId() {
        return importacaoId;
    }

    public int getNumero() {
        return numero;
    }

    public boolean isSucesso() {
        return sucesso;
    }

    public String getMensagem() {
        return mensagem;
    }
}
