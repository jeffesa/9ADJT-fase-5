# Comportamento dos fakes locais (FAKE_BEHAVIOR)

Este documento descreve o comportamento dos adapters fake da TASK-006. Eles executam o MVP local sem AWS real, DynamoDB real ou LocalStack obrigatório.

## Criação e reset do estado

`FakePersistence` cria uma instância nova de cada gateway fake, do `SynchronizedAtomicOperation`, do `FakeEventPublisher` e do `FakeNotificationSender`.

`FakeFixtureFactory.create()` cria dados determinísticos com `Clock.fixed` em `2026-01-01T10:00:00Z`. A fixture contém:

- `Unit`, `Service` e janelas compatíveis e incompatíveis.
- `LiberatedSlot` em `AVAILABLE`, `OFFERED` e `RECOVERED`.
- `WaitingInterest` em `WAITING`, `OFFERED` e `FULFILLED`, com pacientes distintos.
- `SlotOffer` `PENDING`, `EXPIRED`, `ACCEPTED` e `DECLINED`.
- Dados de aceite, recusa e reoferta, incluindo um segundo interesse para a reoferta.
- Efeitos `OFFER_CREATED`, `OFFER_ACCEPTED`, `OFFER_DECLINED` e `OFFER_EXPIRED` com IDs distintos.
- Notificações correspondentes, também com IDs distintos.

`FakeFixtureFactory.load(persistence)` carrega o cenário mínimo de consulta, com uma vaga disponível, um interesse `WAITING`, uma oferta `EXPIRED` e os efeitos de criação e expiração. `FakeFixtureFactory.loadAll(persistence)` carrega todos os estados e efeitos da fixture para testes de persistência. Cada chamada a `create`, `load` ou `loadAll` cria objetos independentes.

`FakePersistence.reset()` troca todos os gateways, históricos e a operação atômica por instâncias vazias. Esse método simula reiniciar o processo: nenhum slot, interesse, oferta, evento ou notificação da instância anterior permanece. Os testes devem chamar `reset()` antes de carregar um novo cenário quando reutilizarem a mesma persistência.

## Fakes criados

| Identificador | Tipo |
| --- | --- |
| `FakeSlotGateway` | Implementação fake de `SlotGateway` |
| `FakeInterestGateway` | Implementação fake de `InterestGateway` |
| `FakeOfferGateway` | Implementação fake de `OfferGateway` |
| `FakeMetricsGateway` | Implementação fake de `MetricsGateway` |
| `FakeEventPublisher` | Implementação fake de `EventPublisher` |
| `FakeNotificationSender` | Implementação fake de `NotificationSender` |
| `SynchronizedAtomicOperation` | Implementação fake de `AtomicOperation` |
| `FakePersistence` | Composição dos fakes, com `reset()` |
| `FakeLocalServiceComposition` | Composição local das use cases sobre os fakes |

## Comportamento por gateway

### `FakeSlotGateway`

- `save` grava ou atualiza a vaga pela chave `slotId`.
- `findById` retorna a vaga ou `Optional.empty()`.
- `count` e `all` expõem o estado para testes.

### `FakeInterestGateway`

- `save` grava ou atualiza o interesse pela chave `interestId`; `delete` remove essa chave.
- `findCandidates` mantém apenas interesses `WAITING`, filtra `unitId` e `serviceCode`, ordena por `enteredAt` e depois por `interestId`, e limita o resultado a 100 itens.
- A compatibilidade de janelas continua em `MatchingService.matches`, porque é regra de matching e autorização da aplicação. O gateway recebe as janelas pelo port estável de TASK-004/TASK-005 sem duplicar essa regra.

### `FakeOfferGateway`

- `save` grava ou atualiza a oferta pela chave `offerId`.
- `findById` e `findBySlot` consultam as ofertas persistidas.
- `findPendingBySlot` retorna uma oferta `PENDING` da vaga. O fluxo atômico de `MatchingService` garante que o MVP crie no máximo uma oferta pendente por vaga.
- `findExpiredByNow` retorna ofertas `PENDING` com `expiresAt <= now` e aplica o limite de 100. A fronteira `now == expiresAt` é, portanto, expirada.
- O adapter não rejeita duas ofertas pendentes inseridas diretamente. A garantia de uma pendência pertence ao fluxo atômico, não a uma regra de negócio do fake.

### `FakeMetricsGateway`

- `query(from, to, cursor, limit)` conta vagas criadas em `[from, to)` e vagas `RECOVERED` atualizadas em `[from, to)`.
- `rate` é `recoveredSlotsCount / liberatedSlotsCount`, ou `null` quando não existem vagas liberadas. Nunca há divisão por zero.
- As evidências são ordenadas por `createdAt` e `slotId` antes da paginação. O cursor aponta para a última posição da página anterior; `hasMore` informa se há outra página.
- Uma sequência que repete o cursor da resposta anterior percorre cada evidência uma vez, sem perda ou duplicação. O limite por página é no máximo 100.

### `FakeEventPublisher` e `FakeNotificationSender`

- `FakeEventPublisher.publish` deduplica por `eventId` usando `putIfAbsent`.
- `FakeNotificationSender.send` deduplica por `notificationId` usando `putIfAbsent`.
- O primeiro payload e o primeiro tipo associados a uma chave são preservados.
- A inclusão no mapa e no histórico é sincronizada para chamadas diretas concorrentes. `all()` retorna uma cópia imutável do histórico.
- `MatchingService` forma cada identidade como `<offerId>:<eventType>`. Por isso `OFFER_CREATED`, `OFFER_ACCEPTED`, `OFFER_DECLINED` e `OFFER_EXPIRED` não colidem, inclusive quando pertencem à mesma oferta. A mesma identidade composta é usada na notificação do efeito correspondente.

## Operação atômica e concorrência

`SynchronizedAtomicOperation.execute` é `synchronized`. O fluxo `offerNext` consulta e grava slot, interesse e oferta dentro da mesma operação, evitando que chamadas concorrentes recuperem o mesmo candidato ou criem duas ofertas pendentes para a vaga.

A sincronização dos históricos não substitui essa operação atômica e não contém regra de negócio. Ela apenas preserva a consistência observável de `all()` quando publishers ou senders são chamados diretamente por threads concorrentes.

## Fluxo local determinístico

`FakeLocalServiceComposition` conecta os ports de entrada às use cases existentes e aos gateways de `FakePersistence`. Os testes da composição exercitam criação de vaga, declaração e retirada de interesse, `offerNext`, aceite, recusa, expiração, reoferta, métricas, autorização, publicação de efeitos, notificações, idempotência e `reset()`.

O matching filtra candidatos por unidade, serviço e janela, elimina repetição de paciente e interesse na mesma vaga, ordena por `enteredAt` e `interestId` e considera no máximo 100 candidatos. Ownership e autorização permanecem em `MatchingService` e nas use cases.

## Comparação com DynamoDB

Os cenários seguintes têm resultado comparável a um adapter DynamoDB futuro:

- salvar e consultar slots, interests e offers por suas chaves;
- filtrar candidatos por unidade e serviço, ordenar candidatos e aplicar o limite de 100;
- expirar ofertas com `expiresAt <= now`;
- manter uma oferta pendente no fluxo concorrente de matching;
- deduplicar efeitos por identidade determinística;
- calcular métricas, taxa nula sem denominador e paginação por cursor;
- repetir uma operação idempotente sem criar novo estado observável.

As diferenças aceitas entre o fake e AWS são:

- o fake guarda estado somente em memória e perde dados no reinício;
- `ConcurrentHashMap` e `putIfAbsent` simulam chaves e deduplicação, enquanto DynamoDB usará itens e condições de escrita;
- uma oferta pendente por vaga é garantida pela operação atômica da aplicação no fake, não por uma constraint ou índice DynamoDB;
- a paginação fake usa coleções locais ordenadas e cursor de posição, enquanto DynamoDB usará `LastEvaluatedKey`;
- o `Clock` é injetado e fixo nos testes; AWS terá o relógio do processo e a consistência configurada pelo adapter;
- não há durabilidade, distribuição, retry de rede, throughput ou comportamento de índices DynamoDB no fake.

A TASK-006 não implementa DynamoDB/AWS, REST, JAX-RS, Lambda real, EventBridge, Scheduler, SAM, CloudFormation, SNS, SES ou módulos posteriores.

## Execução determinística

Na raiz do repositório, execute uma suíte por vez:

```text
mvn -B -Dtest='*Fake*Test' test
mvn -B -Dtest='*Persistence*Test' test
mvn -B -Dtest='*UseCaseTest' test
mvn -B clean verify
git diff --check
```

Esses comandos não precisam de credenciais AWS nem de servidor local. Os testes usam `FakeFixtureFactory` e `Clock.fixed`, portanto não dependem da hora do sistema.
