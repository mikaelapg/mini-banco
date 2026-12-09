package com.portfolio.minibanco.erro;

import jakarta.persistence.OptimisticLockException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Tratamento de erros CENTRALIZADO.
 * Em vez de try/catch em todo controller, um lugar so transforma excecao em resposta HTTP.
 * ProblemDetail = formato padrao de erro (RFC 7807), suportado pelo Spring 6.
 *
 * DECISAO TECNICA: "Quais status HTTP voce usaria?"
 *   400 dados invalidos | 404 nao encontrado | 409 conflito | 422 regra de negocio violada
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ContaNaoEncontradaException.class)
    public ProblemDetail contaNaoEncontrada(ContaNaoEncontradaException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({SaldoInsuficienteException.class, TransferenciaInvalidaException.class})
    public ProblemDetail regraDeNegocio(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    }

    /** Lock otimista: outra operacao mexeu na conta ao mesmo tempo. O cliente pode tentar de novo. */
    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
    public ProblemDetail conflito(Exception e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "A conta foi alterada por outra operacao. Tente novamente.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validacao(MethodArgumentNotValidException e) {
        String erros = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Dados invalidos");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, erros);
    }
}
