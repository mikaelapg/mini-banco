package com.portfolio.minibanco.conta;

import com.portfolio.minibanco.erro.ContaNaoEncontradaException;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/** Endpoints simples so para voce ver os saldos mudando. */
@RestController
@RequestMapping("/contas")
public class ContaController {

    private final ContaRepository repository;

    // Injecao de dependencia pelo CONSTRUTOR (a forma recomendada: facilita teste e deixa o campo final)
    public ContaController(ContaRepository repository) {
        this.repository = repository;
    }

    public record ContaResponse(String id, String titular, BigDecimal saldo) {
        static ContaResponse de(Conta c) {
            return new ContaResponse(c.getId(), c.getTitular(), c.getSaldo());
        }
    }

    @GetMapping
    public List<ContaResponse> listar() {
        // Stream: transforma cada Conta (entidade) em ContaResponse (DTO)
        return repository.findAll().stream()
                .map(ContaResponse::de)
                .toList();
    }

    @GetMapping("/{id}")
    public ContaResponse buscar(@PathVariable String id) {
        // Optional: findById pode nao achar -> lancamos uma excecao clara
        return repository.findById(id)
                .map(ContaResponse::de)
                .orElseThrow(() -> new ContaNaoEncontradaException(id));
    }
}
