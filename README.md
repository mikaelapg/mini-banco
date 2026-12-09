# 🏦 Mini Banco

API de transferências bancárias em **Java 21 + Spring Boot 3**, com foco nos problemas reais de sistemas financeiros:
**idempotência, concorrência, consistência entre banco e mensageria (padrão Outbox) e processamento assíncrono com Kafka**.

## Tecnologias

Java 21 · Spring Boot 3 · Spring Data JPA · PostgreSQL · Apache Kafka · JUnit 5 · Mockito · Docker Compose

## Arquitetura

```
Cliente ──POST /transferencias──▶ Controller ──▶ Service ──▶ PostgreSQL
                                                   │        (conta + transferência + outbox
                                                   │         na MESMA transação)
                                                   ▼
                                           OutboxPublisher (a cada 2s)
                                                   │
                                                   ▼
                                     Kafka: tópico "transferencias"
                                                   │
                                                   ▼
                                       NotificacaoConsumer
                                   (idempotente, retry + DLT)
```

## Como rodar

Pré-requisitos: Java 21, Maven e Docker.

```bash
docker compose up -d        # sobe PostgreSQL e Kafka
mvn spring-boot:run         # sobe a aplicação na porta 8080
mvn test                    # roda os testes (não precisa de Docker)
```

### Testando

```bash
# Ver as contas (A = Alice com 1000, B = Bruno com 500)
curl localhost:8080/contas

# Transferir 100 de A para B
curl -X POST localhost:8080/transferencias \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: teste-1" \
  -d '{"contaOrigem":"A","contaDestino":"B","valor":100.00}'

# Mande o MESMO comando de novo: o saldo NÃO muda (idempotência!)
curl localhost:8080/contas
```

Olhe o console: você vai ver o OutboxPublisher publicando e o consumidor logando `📩 Notificando...`.

---

# 🧭 Decisões técnicas

## Mapa do código

| # | Arquivo | Conceitos | Problema que resolve |
|---|---------|----------------|---------------------------|
| 1 | `conta/Conta.java` | BigDecimal, `@Version` | "Por que não usar double?" / "Dois saques ao mesmo tempo?" |
| 2 | `transferencia/TransferenciaRequest.java` | DTO, record, validação | "Por que não expor a entidade?" |
| 3 | `transferencia/TransferenciaController.java` | Camadas, REST, status 201 | "Como você estrutura uma API?" |
| 4 | `transferencia/TransferenciaService.java` ⭐ | `@Transactional`, idempotência, Outbox | "Cliente cobrado 2x?" / "Banco salvou mas Kafka falhou?" |
| 5 | `outbox/OutboxPublisher.java` | Kafka producer, chave e partição | "Como garantir a ordem dos eventos?" |
| 6 | `notificacao/NotificacaoConsumer.java` | Kafka consumer, idempotência | "Mensagem pode chegar 2x?" / "Por que mensageria?" |
| 7 | `notificacao/KafkaConfig.java` | Retry + DLT | "E se a mensagem falhar sempre?" |
| 8 | `erro/GlobalExceptionHandler.java` | `@RestControllerAdvice`, status HTTP | "Como você trata erros?" |
| 9 | `TransferenciaServiceTest.java` | JUnit 5, Mockito, AAA | "Como você testa?" |

## Por que cada escolha

**Por que mensageria e não REST direto?**
Desacoplamento. Se o outro serviço cair, a mensagem fica guardada. REST é uma ligação; mensageria é um e-mail.

**Kafka × RabbitMQ?**
Kafka: alto volume, guarda histórico, dá para reprocessar e mantém a ordem por partição.
RabbitMQ: fila de tarefas, roteamento flexível, a mensagem some depois de consumida.

**Como garantir a ordem no Kafka?**
A ordem só existe dentro de uma partição. Use uma chave (ex.: id da conta), e os eventos da mesma conta caem na mesma partição.

**Banco salvou, Kafka falhou?**
Padrão Outbox: salva o evento numa tabela na mesma transação, e um processo separado publica depois.

**Transação envolvendo vários microsserviços?**
Padrão Saga: cada serviço faz a sua parte; se um falhar, os outros executam uma compensação (ex.: estorno).

**Cliente cobrado duas vezes?**
Idempotency-Key com UNIQUE no banco. Chave repetida → devolve o resultado anterior.

**Dois saques simultâneos?**
Lock otimista (`@Version`): quem chegar depois recebe erro e tenta de novo. Ou lock pessimista (`SELECT ... FOR UPDATE`).

**API externa lenta ou fora?**
Timeout + retry com backoff + circuit breaker (Resilience4j).

**Teste unitário × integração?**
Unitário: uma classe isolada, com mocks, rápido. Integração: várias partes juntas, com banco e Kafka reais (Testcontainers).

## Próximos passos

- Testcontainers para testes de integração com PostgreSQL e Kafka reais
- Flyway para versionar o banco
- Guardar os eventos processados no banco/Redis em vez de memória
- Resilience4j, métricas com Actuator e deploy na AWS (ECS + RDS + MSK)
