package com.portfolio.minibanco.conta;

import com.portfolio.minibanco.erro.SaldoInsuficienteException;
import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Uma conta bancaria.
 *
 * DECISAO TECNICA: "Por que BigDecimal e nao double?"
 *   double nao representa decimais com exatidao: 0.1 + 0.2 = 0.30000000000000004.
 *   Em dinheiro, isso vira centavos sumindo. BigDecimal e exato.
 *
 * DECISAO TECNICA: "Dois saques ao mesmo tempo na mesma conta. Como evitar saldo errado?"
 *   O campo @Version faz LOCK OTIMISTA: cada UPDATE confere a versao.
 *   Se outra transacao alterou a conta antes, a versao mudou e o Hibernate
 *   lanca OptimisticLockException. Nenhum dos dois "sobrescreve" o outro.
 */
@Entity
public class Conta {

    @Id
    private String id;

    private String titular;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldo;

    @Version
    private Long versao;

    protected Conta() {
        // exigido pelo JPA
    }

    public Conta(String id, String titular, BigDecimal saldoInicial) {
        this.id = id;
        this.titular = titular;
        this.saldo = saldoInicial;
    }

    /** A regra de negocio fica DENTRO da entidade: a conta sabe se pode ser debitada. */
    public void debitar(BigDecimal valor) {
        if (saldo.compareTo(valor) < 0) {   // compareTo! Nunca use equals/== com BigDecimal
            throw new SaldoInsuficienteException(id);
        }
        saldo = saldo.subtract(valor);
    }

    public void creditar(BigDecimal valor) {
        saldo = saldo.add(valor);
    }

    public String getId() { return id; }
    public String getTitular() { return titular; }
    public BigDecimal getSaldo() { return saldo; }
    public Long getVersao() { return versao; }
}
