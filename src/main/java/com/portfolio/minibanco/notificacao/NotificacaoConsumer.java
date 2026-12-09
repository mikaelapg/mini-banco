package com.portfolio.minibanco.notificacao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simula OUTRO microsservico (ex.: o de notificacoes) que reage as transferencias.
 * Na vida real ele estaria em outro projeto; aqui fica junto para facilitar o estudo.
 *
 * DECISAO TECNICA: "Por que usar mensageria em vez de chamar o servico por REST?"
 *   Desacoplamento: o servico de transferencia nao depende do de notificacao estar no ar.
 *   Se a notificacao cair, as mensagens ficam guardadas no Kafka esperando.
 *
 * DECISAO TECNICA: "A mesma mensagem pode chegar duas vezes?"
 *   Sim (at-least-once). Por isso o consumidor e IDEMPOTENTE: guarda os ids ja processados
 *   e ignora repetidos. (Aqui usamos um Set em memoria para simplificar;
 *   em producao seria uma tabela no banco ou Redis.)
 *
 * DECISAO TECNICA: "E se o processamento falhar sempre?"
 *   O KafkaConfig tenta 3 vezes e depois manda a mensagem para a DLT (Dead Letter Topic),
 *   para nao travar a fila. Alguem analisa depois.
 */
@Component
public class NotificacaoConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoConsumer.class);

    private final ObjectMapper objectMapper;
    private final Set<String> processados = ConcurrentHashMap.newKeySet();

    public NotificacaoConsumer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.topico-transferencias}", groupId = "notificacao")
    public void consumir(String mensagem) throws Exception {
        JsonNode evento = objectMapper.readTree(mensagem);
        String id = evento.get("transferenciaId").asText();

        // IDEMPOTENCIA no consumidor: Set.add devolve false se o id ja estava la
        if (!processados.add(id)) {
            log.info("Evento {} repetido, ignorando", id);
            return;
        }

        log.info("📩 Notificando: transferencia de R$ {} da conta {} para a conta {}",
                evento.get("valor").asText(),
                evento.get("contaOrigem").asText(),
                evento.get("contaDestino").asText());
    }
}
