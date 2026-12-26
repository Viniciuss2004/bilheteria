package com.viniciusandrade.bilheteria.ingresso;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import com.viniciusandrade.bilheteria.lote.Lote;

@Entity
public class Ingresso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código público do ingresso. O id sequencial fica interno, para não revelar quantos foram vendidos. */
    private UUID codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Lote lote;

    private String nomeParticipante;
    private String emailParticipante;
    private LocalDateTime compradoEm;

    /** Exigido pelo JPA. */
    protected Ingresso() {
    }

    public Ingresso(Lote lote, String nome, String email, LocalDateTime compradoEm) {
        this.codigo = UUID.randomUUID();
        this.lote = lote;
        this.nomeParticipante = nome;
        this.emailParticipante = email;
        this.compradoEm = compradoEm;
    }

    public Long getId() {
        return id;
    }

    public UUID getCodigo() {
        return codigo;
    }

    public Lote getLote() {
        return lote;
    }

    public String getNomeParticipante() {
        return nomeParticipante;
    }

    public String getEmailParticipante() {
        return emailParticipante;
    }

    public LocalDateTime getCompradoEm() {
        return compradoEm;
    }
}
