package com.portfolio.minibanco.conta;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Cria duas contas de exemplo quando a aplicacao sobe (se ainda nao existirem). */
@Component
public class CargaInicial implements CommandLineRunner {

    private final ContaRepository repository;

    public CargaInicial(ContaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() == 0) {
            repository.save(new Conta("A", "Alice", new BigDecimal("1000.00")));
            repository.save(new Conta("B", "Bruno", new BigDecimal("500.00")));
        }
    }
}
