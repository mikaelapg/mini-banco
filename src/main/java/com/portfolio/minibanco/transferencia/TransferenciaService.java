package com.portfolio.minibanco.transferencia;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.minibanco.conta.Conta;
import com.portfolio.minibanco.conta.ContaRepository;
import com.portfolio.minibanco.erro.ContaNaoEncontradaException;
import com.portfolio.minibanco.erro.TransferenciaInvalidaException;
import com.portfolio.minibanco.outbox.OutboxEvent;
import com.portfolio.minibanco.outbox.OutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * O CORACAO DO PROJETO. Leia este arquivo com calma.
 *
 * O que acontece numa transferencia:
 *   1. Ja existe transferencia com essa Idempotency-Key? -> devolve ela (nao cobra de novo)
 *   2. Busca as duas contas
 *   3. Debita a origem e credita o destino
 *   4. Salva a transferencia
 *   5. Salva um evento na tabela OUTBOX (na MESMA transacao)
 *
 * DECISAO TECNICA: "Para que serve o @Transactional?"
 *   Tudo dentro do metodo vira UMA transacao no banco: ou tudo da certo (commit)
 *   ou nada acontece (rollback). Se der erro depois do debito, o debito e desfeito.
 *   Por padrao, faz rollback em RuntimeException.
 *
 * DECISAO TECNICA: "Salvei no banco mas o Kafka falhou. E agora?"
 *   -> PADRAO OUTBOX. Nao mandamos para o Kafka aqui dentro.
 *      Gravamos o evento numa tabela (outbox) na MESMA transacao da transferencia.
 *      Ou os dois sao gravados, ou nenhum. Depois, o OutboxPublisher le essa tabela
 *      e publica no Kafka. Se o Kafka estiver fora, ele tenta de novo depois.
 *      Resultado: nunca existe transferencia sem evento, nem evento sem transferencia.
 */
@Service
public class TransferenciaService {

    private final ContaRepository contaRepository;
    private final TransferenciaRepository transferenciaRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public TransferenciaService(ContaRepository contaRepository,
                                TransferenciaRepository transferenciaRepository,
                                OutboxRepository outboxRepository,
                                ObjectMapper objectMapper) {
        this.contaRepository = contaRepository;
        this.transferenciaRepository = transferenciaRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Transferencia transferir(String idempotencyKey, TransferenciaRequest req) {

        // 1. IDEMPOTENCIA: essa operacao ja foi feita? Entao so devolve o resultado anterior.
        var existente = transferenciaRepository.findByIdempotencyKey(idempotencyKey);
        if (existente.isPresent()) {
            return existente.get();
        }

        if (req.contaOrigem().equals(req.contaDestino())) {
            throw new TransferenciaInvalidaException("Conta de origem e destino sao iguais");
        }

        // 2. Busca as contas (Optional -> excecao clara se nao existir)
        Conta origem = contaRepository.findById(req.contaOrigem())
                .orElseThrow(() -> new ContaNaoEncontradaException(req.contaOrigem()));
        Conta destino = contaRepository.findById(req.contaDestino())
                .orElseThrow(() -> new ContaNaoEncontradaException(req.contaDestino()));

        // 3. Regra de negocio (a propria Conta valida o saldo)
        origem.debitar(req.valor());
        destino.creditar(req.valor());
        // Nao precisa chamar save() nas contas: dentro do @Transactional o JPA
        // detecta a mudanca ("dirty checking") e faz o UPDATE no commit,
        // conferindo o @Version (lock otimista).

        // 4. Registra a transferencia
        Transferencia transferencia = transferenciaRepository.save(
                new Transferencia(idempotencyKey, origem.getId(), destino.getId(), req.valor()));

        // 5. OUTBOX: grava o evento na mesma transacao
        outboxRepository.save(new OutboxEvent(
                "TRANSFERENCIA_REALIZADA",
                origem.getId(),             // vira a CHAVE no Kafka (ordem por conta)
                paraJson(transferencia)));

        return transferencia;
    }

    private String paraJson(Transferencia t) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "transferenciaId", t.getId().toString(),
                    "contaOrigem", t.getContaOrigem(),
                    "contaDestino", t.getContaDestino(),
                    "valor", t.getValor().toPlainString()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Erro ao gerar JSON do evento", e);
        }
    }
}
