package com.portfolio.minibanco.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * O "carteiro" do padrao Outbox.
 * A cada 2 segundos: le os eventos nao publicados, manda para o Kafka e marca como publicados.
 *
 * DECISAO TECNICA: "Por que a CHAVE da mensagem importa no Kafka?"
 *   O Kafka escolhe a PARTICAO pela chave. Mesma chave -> mesma particao.
 *   A ordem so e garantida DENTRO de uma particao.
 *   Usando o id da conta como chave, todos os eventos da conta A ficam em ordem.
 *
 * Detalhe honesto (importante entender):
 *   Se a aplicacao cair DEPOIS de enviar ao Kafka e ANTES de marcar como publicado,
 *   o evento sera enviado de novo. Ou seja: entrega "pelo menos uma vez" (at-least-once).
 *   Por isso o CONSUMIDOR precisa ser idempotente (ver NotificacaoConsumer).
 */
@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topico;

    public OutboxPublisher(OutboxRepository repository,
                           KafkaTemplate<String, String> kafkaTemplate,
                           @Value("${app.kafka.topico-transferencias}") String topico) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.topico = topico;
    }

    @Scheduled(fixedDelay = 2000)
    @Transactional
    public void publicarPendentes() {
        for (OutboxEvent evento : repository.findTop100ByPublicadoFalseOrderByCriadoEmAsc()) {
            try {
                // .get() espera o Kafka confirmar. Se falhar, cai no catch e tentamos no proximo ciclo.
                kafkaTemplate.send(topico, evento.getChave(), evento.getPayload()).get();
                evento.marcarComoPublicado();
                log.info("Evento {} publicado no topico {}", evento.getId(), topico);
            } catch (Exception e) {
                log.warn("Kafka indisponivel, tentaremos de novo depois. Evento {}", evento.getId());
                return; // para aqui para nao embaralhar a ordem dos eventos
            }
        }
    }
}
