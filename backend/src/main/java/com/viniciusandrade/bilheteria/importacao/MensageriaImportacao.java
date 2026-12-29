package com.viniciusandrade.bilheteria.importacao;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Tudo que fala com o RabbitMQ fica aqui; o ImportacaoService não sabe que existe uma fila. */
@Component
public class MensageriaImportacao {

    private final RabbitTemplate rabbit;
    private final ImportacaoService service;

    public MensageriaImportacao(RabbitTemplate rabbit, ImportacaoService service) {
        this.rabbit = rabbit;
        this.service = service;
    }

    /**
     * Só publica depois do commit. Se a mensagem saísse antes, o consumidor poderia procurar
     * uma importação que ainda não está no banco (ou que nem vai estar, se der rollback).
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publicar(ImportacaoSolicitada evento) {
        rabbit.convertAndSend(RabbitConfig.FILA, evento);
    }

    @RabbitListener(queues = RabbitConfig.FILA)
    public void processar(ImportacaoSolicitada mensagem) {
        service.processar(mensagem.importacaoId());
    }

    @RabbitListener(queues = RabbitConfig.FILA_ERROS)
    public void marcarFalha(ImportacaoSolicitada mensagem) {
        service.marcarFalha(mensagem.importacaoId());
    }
}
