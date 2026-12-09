package com.portfolio.minibanco.erro;

public class ContaNaoEncontradaException extends RuntimeException {
    public ContaNaoEncontradaException(String contaId) {
        super("Conta nao encontrada: " + contaId);
    }
}
