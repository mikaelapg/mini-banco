package com.portfolio.minibanco.outbox;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Uma linha da tabela OUTBOX = um evento esperando para ser publicado no Kafka.
 * Veja a explicacao completa do padrao no TransferenciaService.
 */
@Entity
public class OutboxEvent {

    @Id
    private UUID id;

    private String tipo;

    /** Chave da mensagem no Kafka (usamos o id da conta de origem). */
    private String chave;

    @Column(length = 4000)
    private String payload;

    private boolean publicado;

    private Instant criadoEm;

    protected OutboxEvent() {
    }

    public OutboxEvent(String tipo, String chave, String payload) {
        this.id = UUID.randomUUID();
        this.tipo = tipo;
        this.chave = chave;
        this.payload = payload;
        this.publicado = false;
        this.criadoEm = Instant.now();
    }

    public void marcarComoPublicado() {
        this.publicado = true;
    }

    public UUID getId() { return id; }
    public String getTipo() { return tipo; }
    public String getChave() { return chave; }
    public String getPayload() { return payload; }
    public boolean isPublicado() { return publicado; }
}
