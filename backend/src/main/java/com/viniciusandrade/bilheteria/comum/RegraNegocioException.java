package com.viniciusandrade.bilheteria.comum;

/** Pedido válido no formato, mas que quebra uma regra do negócio. Vira 422. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
