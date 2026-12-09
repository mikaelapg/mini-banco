package com.portfolio.minibanco.erro;

public class TransferenciaInvalidaException extends RuntimeException {
    public TransferenciaInvalidaException(String mensagem) {
        super(mensagem);
    }
}
