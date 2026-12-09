package com.portfolio.minibanco.transferencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TransferenciaRepository extends JpaRepository<Transferencia, UUID> {

    // O Spring gera o SQL a partir do NOME do metodo:
    // SELECT * FROM transferencia WHERE idempotency_key = ?
    Optional<Transferencia> findByIdempotencyKey(String idempotencyKey);
}
