package com.portfolio.minibanco.transferencia;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Registro de uma transferencia ja feita.
 *
 * DECISAO TECNICA: "O cliente clicou duas vezes / a rede repetiu a requisicao.
 *                          Como evitar cobrar duas vezes?"
 *   -> IDEMPOTENCIA. O cliente manda um Idempotency-Key unico por operacao.
 *      Guardamos essa chave com UNIQUE no banco. Se a mesma chave chegar de novo,
 *      devolvemos a transferencia que ja existe em vez de processar outra vez.
 *      O UNIQUE e a ultima barreira: mesmo que duas requisicoes iguais cheguem
 *      ao mesmo tempo, o banco so aceita uma.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = "idempotencyKey"))
public class Transferencia {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String idempotencyKey;

    private String contaOrigem;
    private String contaDestino;

    @Column(precision = 19, scale = 2)
    private BigDecimal valor;

    private Instant criadaEm;

    protected Transferencia() {
    }

    public Transferencia(String idempotencyKey, String contaOrigem, String contaDestino, BigDecimal valor) {
        this.id = UUID.randomUUID();
        this.idempotencyKey = idempotencyKey;
        this.contaOrigem = contaOrigem;
        this.contaDestino = contaDestino;
        this.valor = valor;
        this.criadaEm = Instant.now();
    }

    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getContaOrigem() { return contaOrigem; }
    public String getContaDestino() { return contaDestino; }
    public BigDecimal getValor() { return valor; }
    public Instant getCriadaEm() { return criadaEm; }
}
