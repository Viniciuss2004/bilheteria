package com.viniciusandrade.bilheteria.importacao;

/** Evento interno e também a mensagem que vai para a fila. Leva só o id: o conteúdo está no banco. */
public record ImportacaoSolicitada(Long importacaoId) {
}
