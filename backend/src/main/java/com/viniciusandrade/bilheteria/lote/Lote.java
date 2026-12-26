package com.viniciusandrade.bilheteria.lote;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import com.viniciusandrade.bilheteria.comum.RegraNegocioException;
import com.viniciusandrade.bilheteria.evento.Evento;

/**
 * A quantidade disponível só muda por reservarUm(): não existe setter.
 * Assim a regra de venda fica num lugar só e não tem como ser contornada.
 */
@Entity
public class Lote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Evento evento;

    private String codigo;
    private LocalDateTime fimVendas;
    private int quantidadeTotal;
    private int quantidadeDisponivel;

    /** Exigido pelo JPA. */
    protected Lote() {
    }

    public Lote(Evento evento, String codigo, LocalDateTime fimVendas, int quantidade) {
        if (quantidade <= 0) {
            throw new RegraNegocioException("A quantidade do lote deve ser maior que zero");
        }
        this.evento = evento;
        this.codigo = codigo;
        this.fimVendas = fimVendas;
        this.quantidadeTotal = quantidade;
        this.quantidadeDisponivel = quantidade;
    }

    public void reservarUm(LocalDateTime agora) {
        if (agora.isAfter(fimVendas)) {
            throw new RegraNegocioException("As vendas do lote %s já encerraram".formatted(codigo));
        }
        if (quantidadeDisponivel == 0) {
            throw new RegraNegocioException("Lote %s esgotado".formatted(codigo));
        }
        quantidadeDisponivel--;
    }

    public Situacao situacao(LocalDateTime agora) {
        if (agora.isAfter(fimVendas)) {
            return Situacao.ENCERRADO;
        }
        return quantidadeDisponivel == 0 ? Situacao.ESGOTADO : Situacao.A_VENDA;
    }

    public enum Situacao { A_VENDA, ESGOTADO, ENCERRADO }

    public Long getId() {
        return id;
    }

    public Evento getEvento() {
        return evento;
    }

    public String getCodigo() {
        return codigo;
    }

    public LocalDateTime getFimVendas() {
        return fimVendas;
    }

    public int getQuantidadeTotal() {
        return quantidadeTotal;
    }

    public int getQuantidadeDisponivel() {
        return quantidadeDisponivel;
    }
}
