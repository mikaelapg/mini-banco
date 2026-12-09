package com.portfolio.minibanco.transferencia;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.minibanco.conta.Conta;
import com.portfolio.minibanco.conta.ContaRepository;
import com.portfolio.minibanco.erro.SaldoInsuficienteException;
import com.portfolio.minibanco.outbox.OutboxEvent;
import com.portfolio.minibanco.outbox.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * TESTE UNITARIO: testa so a classe TransferenciaService, sem banco e sem Kafka.
 * Os repositorios sao MOCKS (objetos falsos que a gente controla com o Mockito).
 *
 * Estrutura de cada teste: DADO (arrange) / QUANDO (act) / ENTAO (assert).
 *
 * Rodar: mvn test   (nao precisa de Docker para estes testes)
 */
@ExtendWith(MockitoExtension.class)
class TransferenciaServiceTest {

    @Mock ContaRepository contaRepository;
    @Mock TransferenciaRepository transferenciaRepository;
    @Mock OutboxRepository outboxRepository;

    TransferenciaService service;

    @BeforeEach
    void setUp() {
        service = new TransferenciaService(contaRepository, transferenciaRepository,
                outboxRepository, new ObjectMapper());
    }

    @Test
    void deveTransferirEGravarEventoNoOutbox() {
        // DADO
        var origem = new Conta("A", "Alice", new BigDecimal("1000.00"));
        var destino = new Conta("B", "Bruno", new BigDecimal("500.00"));
        when(transferenciaRepository.findByIdempotencyKey("chave-1")).thenReturn(Optional.empty());
        when(contaRepository.findById("A")).thenReturn(Optional.of(origem));
        when(contaRepository.findById("B")).thenReturn(Optional.of(destino));
        when(transferenciaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // QUANDO
        service.transferir("chave-1", new TransferenciaRequest("A", "B", new BigDecimal("100.00")));

        // ENTAO
        assertThat(origem.getSaldo()).isEqualByComparingTo("900.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("600.00");
        verify(outboxRepository).save(any(OutboxEvent.class)); // o evento foi para o outbox
    }

    @Test
    void naoDeveCobrarDuasVezesComAMesmaChave() {
        // DADO: ja existe uma transferencia com essa chave
        var jaFeita = new Transferencia("chave-1", "A", "B", new BigDecimal("100.00"));
        when(transferenciaRepository.findByIdempotencyKey("chave-1")).thenReturn(Optional.of(jaFeita));

        // QUANDO
        var resultado = service.transferir("chave-1",
                new TransferenciaRequest("A", "B", new BigDecimal("100.00")));

        // ENTAO: devolve a mesma e NAO mexe em conta nenhuma
        assertThat(resultado).isSameAs(jaFeita);
        verifyNoInteractions(contaRepository, outboxRepository);
    }

    @Test
    void deveFalharSemSaldo() {
        var origem = new Conta("A", "Alice", new BigDecimal("50.00"));
        var destino = new Conta("B", "Bruno", new BigDecimal("0.00"));
        when(transferenciaRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(contaRepository.findById("A")).thenReturn(Optional.of(origem));
        when(contaRepository.findById("B")).thenReturn(Optional.of(destino));

        assertThatThrownBy(() -> service.transferir("chave-2",
                new TransferenciaRequest("A", "B", new BigDecimal("100.00"))))
                .isInstanceOf(SaldoInsuficienteException.class);

        verify(outboxRepository, never()).save(any()); // nenhum evento gerado
    }
}
