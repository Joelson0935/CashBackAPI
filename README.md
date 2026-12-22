# CashBackAPI

[![CI](https://github.com/Joelson0935/CashBackAPI/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/Joelson0935/CashBackAPI/actions/workflows/ci.yml)

Serviço de cashback orientado a eventos, feito com Java 21, Spring Boot e Apache Kafka.

Ele consome os pagamentos publicados pela [PayFlowAPI](https://github.com/Joelson0935/PayFlowAPI) e credita 2% de cashback na carteira da conta, com três garantias:

- **Nenhum cashback em dobro**, mesmo quando o mesmo evento chega mais de uma vez.
- **Nenhum crédito perdido**, mesmo com vários pagamentos da mesma conta ao mesmo tempo.
- **Nenhuma mensagem esquecida**: falha temporária ganha novas tentativas, e o que não tem conserto fica guardado para análise e reprocessamento.

Faz parte do **PayFlow**, um projeto com dois microsserviços que conversam só por eventos.

## Arquitetura

```mermaid
flowchart LR
    payflow[PayFlowAPI] -->|publica| kafka[[Kafka<br/>pagamento-realizado]]
    kafka --> listener[Listener]
    listener -->|valida e credita| banco[(PostgreSQL<br/>carteira + lancamento_cashback)]
    listener -.->|falha temporária| retry[[retry-0, retry-1, retry-2]]
    retry -.-> listener
    listener -.->|falha permanente<br/>ou tentativas esgotadas| dlt[[pagamento-realizado-dlt]]
    dlt -.->|registra| falhas[(falha_processamento)]
    suporte([Suporte]) -->|POST /falhas/id/reprocessar| falhas
    cliente([Cliente]) -->|GET /carteiras/contaId| banco
```

## Como rodar

Você só precisa do **Docker**. O sistema inteiro sobe pelo compose da [PayFlowAPI](https://github.com/Joelson0935/PayFlowAPI), com as duas APIs, os bancos, o Kafka e o Kafka UI, usando as imagens publicadas no GitHub Container Registry:

```bash
git clone https://github.com/Joelson0935/PayFlowAPI.git
cd PayFlowAPI
docker compose --profile completo up -d
```

| O que abrir | Endereço |
|---|---|
| Swagger da PayFlowAPI | http://localhost:8080/swagger-ui.html |
| Swagger da CashBackAPI | http://localhost:8081/swagger-ui.html |
| Kafka UI | http://localhost:8090 |

Para parar tudo:

```bash
docker compose --profile completo down
```

### Para desenvolver

Aqui você precisa também do **Java 21**. O Kafka é o mesmo da PayFlowAPI, então suba ela primeiro: é ela que cria o tópico `pagamento-realizado`.

Na pasta da PayFlowAPI:

```bash
docker compose up -d
./mvnw spring-boot:run
```

Na pasta da CashBackAPI:

```bash
docker compose up -d
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd spring-boot:run`.

## Como usar

Depois de alguns pagamentos na PayFlowAPI, consulte a carteira da conta:

```bash
curl -s http://localhost:8081/carteiras/7b1e5a52-6c1b-4a7e-9f53-0d2f6a1c8e11
```

```json
{
  "contaId": "7b1e5a52-6c1b-4a7e-9f53-0d2f6a1c8e11",
  "saldoCashback": 2.21,
  "atualizadoEm": "2026-12-21T14:03:12.123456Z",
  "lancamentos": [
    {
      "pagamentoId": "b5f0f805-5de9-4e25-b51a-17b016b4b034",
      "valorPagamento": 100.00,
      "valorCashback": 2.00,
      "criadoEm": "2026-12-21T14:03:12.123456Z"
    },
    {
      "pagamentoId": "2191b336-3d47-40f8-8ccb-b362249e3889",
      "valorPagamento": 10.49,
      "valorCashback": 0.21,
      "criadoEm": "2026-12-21T13:45:12.600921Z"
    }
  ]
}
```

Para ver e reprocessar o que caiu na DLT:

```bash
curl -s http://localhost:8081/falhas
curl -i -X POST http://localhost:8081/falhas/{id}/reprocessar
```

| Endpoint | Situação | Resposta |
|---|---|---|
| `GET /carteiras/{contaId}` | Conta com cashback | `200`, saldo de cashback e extrato do mais novo para o mais antigo |
| | Conta que nunca recebeu cashback | `404` |
| `GET /falhas` | Sempre | `200`, falhas pendentes da mais antiga para a mais nova |
| `POST /falhas/{id}/reprocessar` | Falha pendente | `202`, publica a mensagem de novo |
| | Falha já reprocessada | `409` |
| | Falha que não existe | `404` |

## Decisões técnicas

### Consumidor idempotente: e se o mesmo evento chegar duas vezes?

A PayFlowAPI entrega "pelo menos uma vez", então repetição é normal, e não um erro. O lançamento é gravado com `INSERT ... ON CONFLICT (event_id) DO NOTHING`: se o banco não inserir nenhuma linha, o evento já foi processado e o saldo não é tocado.

Capturar a exceção de chave duplicada não serviria: no PostgreSQL, depois de um erro, a transação inteira fica abortada.

### Soma no saldo: e se dois pagamentos da mesma conta chegarem juntos?

Ler o saldo, somar no Java e gravar perde créditos: as duas transações leem o mesmo valor e uma sobrescreve a outra. Nos testes, de 20 créditos simultâneos com essa abordagem, só 2 entraram no saldo.

Por isso quem soma é o banco, numa única instrução:

```sql
INSERT INTO carteira (conta_id, saldo, atualizado_em) VALUES (:contaId, :valor, :agora)
ON CONFLICT (conta_id) DO UPDATE SET saldo = carteira.saldo + EXCLUDED.saldo
```

### Retry em tópicos, e não na fila

Uma mensagem que falha sai da fila principal e vai para um tópico de retry, com espera crescente. Enquanto ela espera, os outros pagamentos continuam sendo processados.

```mermaid
sequenceDiagram
    participant P as pagamento-realizado
    participant L as Listener
    participant R as retry-0, 1, 2
    participant D as DLT
    P->>L: mensagem
    alt sucesso
        L->>L: credita o cashback
    else falha temporária
        L->>R: espera 1s, 2s e 4s entre as tentativas
        R->>L: tenta de novo
        L->>D: se as 3 novas tentativas falharem
    else falha permanente
        L->>D: direto, sem retry
    end
```

O custo é perder a ordem entre as mensagens. Aqui isso não importa: somar créditos dá o mesmo resultado em qualquer ordem.

### Só tenta de novo o que pode dar certo

Tentar de novo não conserta um JSON quebrado nem um bug. Por isso a regra é uma lista do que **merece** retry, e todo o resto vai direto para a DLT:

| Exceção | Quando acontece |
|---|---|
| `CannotCreateTransactionException` | O banco está fora do ar |
| `JDBCConnectionException` | A conexão falhou durante um comando |
| `SQLTransientException` | O pool de conexões esgotou o tempo de espera |
| `TransientDataAccessException` | Timeout de query, deadlock ou espera por lock |
| `TransactionException` (Hibernate) | A conexão caiu no meio da transação, e o rollback falhou |

A lista saiu de testes derrubando o PostgreSQL de verdade: o banco fora do ar não aparece como `TransientDataAccessException`, como seria de esperar, e a conexão que cai no meio esconde o erro original atrás da falha do rollback.

### DLT com reprocessamento

Cada mensagem que chega à DLT é gravada em `falha_processamento`, com a mensagem completa e o motivo. Depois de corrigir a causa, o suporte reprocessa pela API.

Para dois cliques não publicarem duas vezes, só quem muda o status publica:

```sql
UPDATE falha_processamento SET status = 'REPROCESSADA'
WHERE id = :id AND status = 'PENDENTE'
```

### Saldo e extrato coerentes

A consulta da carteira lê o saldo e depois os lançamentos. Com o isolamento padrão, um crédito confirmado entre as duas leituras apareceria no extrato e não no saldo. A consulta usa `REPEATABLE_READ`, que enxerga uma única foto do banco.

### Arredondamento

O cashback é de 2%, com arredondamento bancário (`HALF_EVEN`): no empate, arredonda para o centavo par. Assim, ao longo de muitas operações, os arredondamentos para cima e para baixo se compensam.

## Testes

```bash
./mvnw verify
```

Os testes usam PostgreSQL e Kafka reais, com Testcontainers. Basta o Docker estar no ar. Entre outros cenários, eles provam que:

- 20 créditos simultâneos na mesma conta somam exatamente 20 vezes;
- o mesmo evento recebido 10 vezes ao mesmo tempo gera 1 lançamento;
- uma falha temporária passa pelos tópicos de retry e termina em crédito;
- um bug ou um evento inválido vai direto para a DLT, sem retry;
- a falha é registrada e, reprocessada, credita o cashback;
- 10 pedidos simultâneos de reprocessamento publicam a mensagem uma única vez.

Os testes de concorrência foram conferidos com contraprova: removendo a proteção, eles falham.

## Limitações conhecidas

- A `TransactionException` do Hibernate também aparece em alguns erros de programação, que gastam as novas tentativas antes de chegar à DLT.
- Em casos raros, a mesma falha pode ser registrada ou reprocessada duas vezes. O consumidor idempotente garante que o saldo não muda.
- O extrato vem inteiro, sem paginação.
- Não há autenticação, deixada de fora desta primeira versão.

## Tecnologias

Java 21 · Spring Boot 4 · Spring Data JPA · Spring Kafka · PostgreSQL 17 · Flyway · Apache Kafka 4 · Docker · Docker Compose · Testcontainers · JUnit 6 · GitHub Actions · GitHub Container Registry
