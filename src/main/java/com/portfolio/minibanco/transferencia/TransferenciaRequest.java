package com.portfolio.minibanco.transferencia;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * DTO de entrada (o JSON que chega no POST).
 *
 * Por que DTO e nao a entidade direto?
 *   - Nao expoe a estrutura do banco para fora.
 *   - O cliente nao consegue mandar campos que nao deveria (ex.: saldo, versao).
 *
 * record (Java 16+): classe imutavel com construtor, getters, equals e hashCode prontos.
 */
public record TransferenciaRequest(
        @NotBlank String contaOrigem,
        @NotBlank String contaDestino,
        @NotNull @DecimalMin(value = "0.01") BigDecimal valor
) {
}
