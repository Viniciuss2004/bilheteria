package com.viniciusandrade.bilheteria.comum;

/**
 * Evento ou lote que não existe. Vira 404.
 * Estende RegraNegocioException para que, na importação por CSV, um lote inexistente
 * seja tratado como erro daquela linha, e não derrube a importação inteira.
 */
public class RecursoNaoEncontradoException extends RegraNegocioException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
