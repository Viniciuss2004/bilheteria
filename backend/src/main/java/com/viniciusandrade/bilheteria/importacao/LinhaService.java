package com.viniciusandrade.bilheteria.importacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.viniciusandrade.bilheteria.ingresso.VendaService;

/**
 * Fica numa classe separada do ImportacaoService de propósito: o @Transactional funciona por proxy,
 * e uma chamada para um método da mesma classe não passa pelo proxy (não abriria transação).
 */
@Service
public class LinhaService {

    private final VendaService vendas;
    private final ImportacaoLinhaRepository linhas;

    public LinhaService(VendaService vendas, ImportacaoLinhaRepository linhas) {
        this.vendas = vendas;
        this.linhas = linhas;
    }

    /** A venda e o registro da linha são gravados juntos: ou os dois, ou nenhum. */
    @Transactional
    public void importar(Long importacaoId, int numero, String lote, String nome, String email) {
        vendas.vender(lote, nome, email);
        linhas.save(new ImportacaoLinha(importacaoId, numero, true, null));
    }

    @Transactional
    public void registrarErro(Long importacaoId, int numero, String mensagem) {
        linhas.save(new ImportacaoLinha(importacaoId, numero, false, mensagem));
    }
}
