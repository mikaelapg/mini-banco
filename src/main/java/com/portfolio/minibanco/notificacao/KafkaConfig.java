package com.portfolio.minibanco.notificacao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * RETRY + DLT (Dead Letter Topic).
 *
 * Se o consumidor lancar excecao:
 *   - tenta de novo 3 vezes, esperando 1 segundo entre cada tentativa;
 *   - se ainda falhar, publica a mensagem em "transferencias.DLT" e segue para a proxima.
 * Assim uma mensagem "envenenada" nao trava o processamento de todas as outras.
 *
 * O Spring Boot usa automaticamente este bean como tratador de erros dos @KafkaListener.
 */
@Configuration
public class KafkaConfig {

    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<String, String> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3));
    }
}
