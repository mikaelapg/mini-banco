package com.portfolio.minibanco.erro;

/** RuntimeException (unchecked): faz o @Transactional dar rollback automaticamente. */
public class SaldoInsuficienteException extends RuntimeException {
    public SaldoInsuficienteException(String contaId) {
        super("Saldo insuficiente na conta " + contaId);
    }
}
