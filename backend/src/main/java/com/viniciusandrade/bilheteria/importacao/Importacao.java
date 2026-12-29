package com.viniciusandrade.bilheteria.importacao;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import com.viniciusandrade.bilheteria.comum.RegraNegocioException;

@Entity
public class Importacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nomeArquivo;

    @Enumerated(EnumType.STRING)
    private StatusImportacao status;

    /** O arquivo fica no banco: o consumidor da fila lê daqui, não precisa de disco compartilhado. */
    private byte[] conteudo;

    private LocalDateTime criadoEm;

    /** Exigido pelo JPA. */
    protected Importacao() {
    }

    public Importacao(String nomeArquivo, byte[] conteudo, LocalDateTime criadoEm) {
        this.nomeArquivo = nomeArquivo;
        this.conteudo = conteudo;
        this.criadoEm = criadoEm;
        this.status = StatusImportacao.PENDENTE;
    }

    public void prepararReprocessamento() {
        if (!status.podeReprocessar()) {
            throw new RegraNegocioException(
                    "Só dá para reprocessar importação FALHOU ou PENDENTE, e esta está %s".formatted(status));
        }
        status = StatusImportacao.PENDENTE;
    }

    public Long getId() {
        return id;
    }

    public String getNomeArquivo() {
        return nomeArquivo;
    }

    public StatusImportacao getStatus() {
        return status;
    }

    public byte[] getConteudo() {
        return conteudo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
