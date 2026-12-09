package com.portfolio.minibanco.outbox;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {

    // SELECT * FROM outbox_event WHERE publicado = false ORDER BY criado_em LIMIT 100
    List<OutboxEvent> findTop100ByPublicadoFalseOrderByCriadoEmAsc();
}
