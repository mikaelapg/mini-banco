package com.portfolio.minibanco.transferencia;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Camadas: Controller (HTTP) -> Service (regra de negocio) -> Repository (banco).
 * O controller e "magro": recebe, valida e delega. Nao tem regra de negocio aqui.
 *
 * Exemplo de chamada:
 *   POST /transferencias
 *   Header: Idempotency-Key: abc-123
 *   Body:   {"contaOrigem":"A","contaDestino":"B","valor":100.00}
 */
@RestController
@RequestMapping("/transferencias")
public class TransferenciaController {

    private final TransferenciaService service;

    public TransferenciaController(TransferenciaService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 201 = recurso criado
    public Transferencia transferir(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                    @Valid @RequestBody TransferenciaRequest request) {
        // @Valid dispara as validacoes do DTO (@NotBlank, @DecimalMin...).
        // Se falhar, o GlobalExceptionHandler devolve 400 com a mensagem.
        return service.transferir(idempotencyKey, request);
    }
}
