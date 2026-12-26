package com.viniciusandrade.bilheteria.evento;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String local;
    private LocalDateTime dataHora;

    /** Exigido pelo JPA. */
    protected Evento() {
    }

    public Evento(String nome, String local, LocalDateTime dataHora) {
        this.nome = nome;
        this.local = local;
        this.dataHora = dataHora;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getLocal() {
        return local;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }
}
