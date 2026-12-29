package com.viniciusandrade.bilheteria.importacao;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String FILA = "bilheteria.importacao";
    public static final String FILA_ERROS = FILA + ".dlq";

    /** Mensagem rejeitada nesta fila vai para a FILA_ERROS (dead letter pela exchange padrão ""). */
    @Bean
    Queue filaImportacao() {
        return QueueBuilder.durable(FILA)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FILA_ERROS)
                .build();
    }

    @Bean
    Queue filaErros() {
        return QueueBuilder.durable(FILA_ERROS).build();
    }

    /** Mensagens em JSON, legíveis no painel do RabbitMQ, em vez de serialização Java. */
    @Bean
    MessageConverter conversorJson() {
        return new JacksonJsonMessageConverter();
    }
}
