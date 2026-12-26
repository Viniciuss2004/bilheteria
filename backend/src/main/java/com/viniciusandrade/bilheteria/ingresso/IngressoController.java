package com.viniciusandrade.bilheteria.ingresso;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.viniciusandrade.bilheteria.ingresso.IngressoDtos.IngressoResposta;
import com.viniciusandrade.bilheteria.ingresso.IngressoDtos.NovaVenda;

@RestController
@RequestMapping("/api/ingressos")
public class IngressoController {

    private final VendaService vendas;

    public IngressoController(VendaService vendas) {
        this.vendas = vendas;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IngressoResposta vender(@RequestBody @Valid NovaVenda dados) {
        return IngressoResposta.de(vendas.vender(dados.codigoLote(), dados.nome(), dados.email()));
    }
}
