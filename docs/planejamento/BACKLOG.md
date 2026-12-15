# BACKLOG — Vaga Certa SUS | Fase 5

> Backlog documental do MVP para o Hackaton-9ADJT.
>
> O produto mantém o nome oficial **Vaga Certa SUS**. Este backlog define um recorte próprio para recuperar vagas de atendimento já liberadas, sem criar um sistema geral de agendamento, regulação clínica ou prontuário.
>
> **Escopo desta etapa:** planejamento. Este arquivo não cria código, `pom.xml`, infraestrutura, template SAM/CloudFormation, workflow ou configuração AWS. O caminho de entrega previsto inclui um único serviço `vaga-service`, adapters locais antes da integração AWS, deploy obrigatório em ambiente de demonstração e um ciclo de CI, Sonar e Quality Gate. SNS e SES permanecem condicionais. O repositório Git existente é `jeffesa/9ADJT-fase-5`, e o GitHub Project existente é `9ADJT-fase-5`. Os contratos, nomes de campos e chaves descritos aqui são especificações para implementação futura.

---

## 1. Direção do produto

O **Vaga Certa SUS** ajuda uma unidade a recuperar um horário de atendimento que ficou disponível por cancelamento ou impossibilidade de comparecimento. O operador registra a vaga liberada, e pacientes que declararam previamente quando conseguem comparecer podem ser considerados para aquela oportunidade específica.

A solução compara somente unidade, serviço e horário. Entre os pacientes compatíveis, a seleção segue a ordem de espera definida pelo momento de entrada da disponibilidade. O sistema cria uma oferta individual com prazo, registra o resultado e permite uma nova tentativa controlada quando a tentativa atual termina sem aceite. A métrica principal é a quantidade de vagas liberadas que terminaram em aceite válido.

O MVP é backend-first e demonstrável por curl, Postman ou Swagger. A primeira prova usa domínio, casos de uso e adapters locais (em memória) antes da integração AWS; a API demonstrável também roda sobre esses adapters. Depois da demonstração local, a fase inclui a persistência DynamoDB e o deploy AWS obrigatório em ambiente de demonstração. O sistema não decide prioridade médica e não substitui a agenda oficial da unidade.

### Hipótese de impacto

Se a unidade registrar uma vaga que realmente ficou disponível e puder cruzá-la com disponibilidades declaradas, então poderá recuperar parte dos horários que seriam perdidos, com menos contato manual e com uma justificativa operacional para cada oferta. A demonstração medirá o resultado em dados fictícios e não fará afirmações sobre impacto populacional sem dados reais.

### Diferencial próprio

O Vaga Certa SUS transforma uma vaga já liberada em uma oportunidade operacional de curta duração. A combinação de disponibilidade declarada, compatibilidade explicável, oferta com prazo, reoferta controlada e métrica de vaga recuperada cria um fluxo pequeno e auditável, em vez de uma plataforma genérica de agenda.

---

## 2. Problema

Vagas de consultas ou procedimentos podem ser liberadas perto do horário de atendimento. Sem uma forma simples de encontrar pacientes que já informaram quando conseguem comparecer, a unidade pode perder o horário ou depender de contatos manuais difíceis de acompanhar. O problema do MVP é a **recuperação operacional de uma vaga liberada**, não a formação de uma agenda completa.

O recorte mantém três limites claros:

- uma entrada representa interesse em uma vaga liberada, não uma consulta marcada;
- compatibilidade significa apenas mesma unidade, mesmo serviço e intervalo que contenha o horário da vaga;
- a seleção é a ordem de espera entre pacientes compatíveis, pelo momento de entrada, sem prioridade clínica.

### Como o problema será medido

Para um período UTC definido como intervalo semiaberto `[from, to)`:

- `vagasLiberadas`: vagas com `createdAt` dentro do período;
- `vagasRecuperadas`: vagas do mesmo conjunto cujo aceite válido ocorreu em `recoveredAt` dentro do período;
- `taxaDeRecuperacao`: `vagasRecuperadas / vagasLiberadas`, quando o denominador for maior que zero; caso contrário, `null`.

Cada vaga conta no máximo uma vez. A métrica é derivada de estados e timestamps operacionais. Não haverá uma entidade separada de analytics.

---

## 3. Proposta de valor

### Para a unidade

- Registrar somente uma vaga que foi realmente liberada.
- Ver os critérios que tornaram um paciente compatível.
- Oferecer o horário a uma pessoa por vez, com prazo explícito.
- Fazer uma nova tentativa controlada sem repetir uma pessoa já tentada para a mesma vaga.
- Medir vagas recuperadas, em vez de contar apenas mensagens enviadas.

### Para o paciente

- Declarar antecipadamente janelas em que consegue comparecer e retirar a declaração enquanto não houver oferta pendente.
- Receber uma oferta específica, com unidade, serviço, horário e prazo.
- Aceitar ou recusar sem fornecer dados clínicos.
- Consultar somente as próprias ofertas.

### Para a avaliação do hackathon

O MVP apresenta um problema concreto de eficiência no SUS, uma solução própria e pequena, regras demonstráveis por API e uma arquitetura compatível com as fases anteriores. A proposta pode ser explicada sem frontend e sem integração nacional.

---

## 4. Personas e atores

### Paciente

Pessoa que declara disponibilidade para uma unidade e um serviço. Pode criar e retirar o próprio interesse, consultar as próprias ofertas e aceitar ou recusar uma oferta dentro do prazo. O MVP usa identificador operacional e um e-mail de contato para notificação; não cadastra prontuário nem dados clínicos.

### Operador da unidade

Pessoa responsável por registrar a vaga liberada, iniciar a próxima oferta da própria unidade, acompanhar o resultado operacional, reprocessar uma notificação pendente e consultar a métrica da unidade autorizada. Não pode alterar a disponibilidade nem aceitar ou recusar uma oferta como se fosse o paciente.

### Componentes técnicos, não atores de negócio

API Gateway, Lambda, Quarkus, DynamoDB, SNS, SES, CloudWatch e IAM são componentes técnicos. Não serão tratados como personas, papéis de negócio ou entidades do domínio.

---

## 5. Escopo do MVP

### Incluído

- Registro de uma vaga de atendimento já liberada por unidade, serviço e horário.
- Declaração de uma ou mais janelas de disponibilidade do paciente, com retirada da declaração.
- Compatibilidade por unidade, serviço e intervalo que contenha o horário da vaga.
- Ordem de espera entre pacientes compatíveis pelo momento de entrada da disponibilidade.
- Uma oferta pendente por vaga, com `expiresAt` explícito.
- Aceite, recusa e expiração previsível da oferta.
- Comando explícito do operador para iniciar a primeira oferta e cada reoferta.
- Reoferta controlada para outro paciente compatível ainda não tentado para aquela vaga.
- Evento `OFFER_CREATED` e adapter de notificação por e-mail como único canal do MVP.
- Métrica derivada de vagas recuperadas, calculada sobre todo o período, com evidências paginadas.
- Autenticação simples de demonstração por bearer token configurado fora do código e autorização por ator e unidade.
- Dados fictícios, fixtures de demonstração, logs operacionais seguros e demonstração backend-first.

### Fora do MVP

- Geolocalização em tempo real, cálculo de rota ou integração com transporte público.
- Priorização clínica, triagem, diagnóstico, avaliação de urgência ou recomendação médica.
- Machine learning, pontuação opaca, otimização matemática complexa ou reordenação por critérios clínicos.
- Prontuário, histórico médico, sintomas, dados clínicos, CPF ou cartão SUS.
- Integração real com sistemas nacionais, centrais de regulação ou agendas oficiais.
- Múltiplos canais de comunicação, aplicativo ou frontend.
- CRUD de consultas, cadastro completo de profissionais, agenda completa ou gestão avançada de unidades.
- Busca aberta de unidades, catálogo nacional de serviços ou disponibilidade em tempo real.
- Alteração parcial de uma disponibilidade (o paciente retira e declara novamente).
- Scheduler recorrente para expirar ofertas, EventBridge, SQS, RabbitMQ, GraphQL, broker adicional ou múltiplas bases.
- Endpoint de administração, seed ou reset exposto pela API.
- Relatórios analíticos avançados, previsão de demanda, auditoria clínica ou gestão financeira.

A vaga precisa existir porque a unidade a liberou. O Vaga Certa SUS apenas tenta recuperá-la e não cria uma agenda paralela.

---

## 6. Decisões propostas e decisões pendentes

As listas abaixo separam o que orienta o backlog do que ainda precisa de confirmação antes da implementação. Uma decisão pendente não é requisito implementado.

### 6.1 Decisões propostas

- **Atores:** somente `PATIENT` e `UNIT_OPERATOR` no MVP.
- **Serviço inicial:** um único `vaga-service` Quarkus contém domínio, aplicação e adapters do fluxo. A notificação é uma porta e um adapter demonstrativo no mesmo serviço; um serviço separado fica como evolução, não como pré-requisito.
- **Gatilho da oferta:** criar a vaga ou a disponibilidade apenas grava dados. O operador inicia a primeira tentativa, ou a próxima tentativa após recusa ou expiração, por `POST /v1/slots/{slotId}/offer-next`. Esse comando é o único gatilho de seleção no MVP.
- **Canal:** e-mail é o único canal de notificação; o adapter demonstrativo registra a mensagem sem envio real.
- **Tecnologia:** Java 17, Maven e Quarkus 3.8.x (referência: 3.8.4, versão usada na fase 4).
- **Arquitetura:** Clean Architecture com dependência `infra → application → domain`; domínio sem anotações de framework; casos de uso dependentes de portas; adapters em `infra`; handlers limitados a entrada, autenticação, conversão e resposta.
- **Primeira entrega:** domínio e casos de uso com repositórios em memória (fake/local), antes de persistência ou AWS real.
- **API demonstrável sobre adapters locais:** a API HTTP (TASK-008) compõe o domínio com os repositórios em memória e executa o fluxo completo sem DynamoDB e sem AWS. A demonstração oficial, os dois vídeos e o relatório não dependem do DynamoDB.
- **Persistência física posterior:** DynamoDB (TASK-007) começa depois da demonstração local (TASK-014) e é dependência do deploy AWS obrigatório. A modelagem física está registrada na seção 7.5.
- **AWS mínimo obrigatório:** API Gateway, Lambda, DynamoDB, CloudWatch e IAM de menor privilégio formam o caminho principal de deploy da fase. SNS e SES ficam como adapters de evolução e podem permanecer condicionais; não bloqueiam o deploy principal.
- **Evento:** `OFFER_CREATED`, emitido depois que a oferta for persistida. No MVP o publisher é um adapter local; publicação em SNS é evolução.
- **Fronteira de idempotência:** a unidade de idempotência é o `eventId`, gerado uma vez e gravado na própria `SlotOffer`. Não há tabela ou fila separada de eventos processados. Cada estágio é protegido por atualização condicional sobre o status da oferta (seção 7.3). A durabilidade é a da persistência da oferta: memória no adapter local e DynamoDB no ambiente AWS.
- **Estados separados:** `eventStatus` descreve somente a publicação de `OFFER_CREATED`; `notificationStatus` descreve somente o envio da mensagem. Os dois nunca são sobrescritos um pelo outro.
- **Expiração:** todos os timestamps são `Instant` em UTC e o caso de uso recebe um `Clock` injetável. O aceite só é válido quando `now.isBefore(expiresAt)`; em `now == expiresAt` a oferta é tratada como expirada. Toda operação que carrega uma oferta `PENDING` vencida a materializa como `EXPIRED` antes de decidir (seção 7.2).
- **Retirada durante oferta:** `DELETE` de um interesse em `OFFERED` retorna `409 INTEREST_IN_OFFER`; o caminho de saída é recusar a oferta.
- **Origem dos dados no contrato:** `patientId`, `unitId` do operador e `actorId` vêm sempre do principal autenticado, nunca do corpo da requisição. O contato de notificação (`email`) vem do corpo da declaração de disponibilidade.
- **Autorização da demonstração:** bearer token de demonstração fornecido por variável de ambiente e convertido em um principal interno com ator e unidade. Tokens não são versionados nem persistidos. A migração futura para OIDC ou Cognito não altera o domínio.
- **Fixtures sem endpoint administrativo:** a demonstração usa principais fictícios carregados de configuração local não versionada e um roteiro de chamadas de preparação. O reset do adapter local é reiniciar o processo (TASK-017). Não há endpoint de seed ou reset.
- **Entrega ao avaliador:** um arquivo `.txt` com o link público do Drive, que contém os dois vídeos e o relatório (TASK-018).
- **Privacidade:** armazenar somente identificadores operacionais e o e-mail estritamente necessário para a notificação; nenhum dado clínico.

### 6.2 Decisões pendentes

- **Canal real:** confirmar se o SES será habilitado ou se o adapter demonstrativo será suficiente para a entrega. Proposta: adapter demonstrativo; essa decisão não bloqueia o deploy principal.
- **Política de operação AWS:** confirmar a região e os nomes finais do ambiente de demonstração, mantendo o deploy principal obrigatório e reproduzível por configuração externa.
- **Sonar:** confirmar o uso de SonarCloud ou de uma instância SonarQube, mantendo o Quality Gate obrigatório no CI.
- **Política de retenção:** confirmar por quanto tempo registros operacionais e eventos serão mantidos fora do ambiente de demonstração.
- **Limite de referências lidas por tentativa:** confirmar se 100 atende ao cenário fictício; ampliar é evolução, não mudança da regra de compatibilidade.
- **Prazo padrão da oferta:** confirmar o valor configurável (`expiresAt = createdAt + prazo`) usado fora da demonstração. Proposta: 30 minutos; o perfil de demonstração usa um valor curto configurável para mostrar a expiração sem edição de código.
- **Repositório de código:** o código será publicado no repositório existente `jeffesa/9ADJT-fase-5`, público para a avaliação, com trabalho e publicação na branch `develop`. O GitHub Project `9ADJT-fase-5` permanece privado; as fases 1 a 4 são somente referência de análise.
- **Equipe:** nomes e funções dos integrantes (até cinco) para a introdução do vídeo de pitch e para o relatório.

Não são decisões pendentes: o nome **Vaga Certa SUS**, o recorte de vaga liberada, os dois atores de negócio, a compatibilidade operacional, a ordem de espera entre compatíveis, o comando explícito de oferta, a oferta com prazo, a reoferta sem repetição e a métrica de vaga recuperada.

---

## 7. Modelo funcional mínimo

### 7.1 Entidades

#### `LiberatedSlot`

Representa exclusivamente uma vaga liberada pela unidade.

- `slotId`
- `unitId`, derivado do principal do operador
- `serviceCode`
- `scheduledAt`
- `releaseReason`: `CANCELLATION`, `RESCHEDULING`, `EXPECTED_ABSENCE`, `OTHER`; motivo operacional, sem dado clínico
- `status`: `AVAILABLE`, `OFFERED`, `RECOVERED`
- `createdAt`, `updatedAt`
- `recoveredAt`, preenchido somente após aceite válido

#### `WaitingInterest`

Representa a disponibilidade declarada pelo paciente para uma combinação de unidade e serviço. É o registro canônico das janelas.

- `interestId`
- `patientId`, derivado do principal do paciente
- `unitId`, `serviceCode`
- `availabilityWindows`: de 1 a 5 intervalos `[start, end)` em UTC, cada um com `start < end`, `end` posterior ao instante da declaração e duração máxima de 7 dias
- `notificationContact`: apenas `email`
- `enteredAt`, definido pelo `Clock` do servidor na declaração, em UTC com precisão de milissegundos e formato fixo `yyyy-MM-dd'T'HH:mm:ss.SSS'Z'`
- `status`: `WAITING`, `OFFERED`, `FULFILLED`, `WITHDRAWN`

#### `SlotOffer`

Representa uma tentativa de oferta para uma vaga e um paciente compatível.

- `offerId`
- `slotId`, `interestId`, `patientId`
- `unitId`, `serviceCode`, `scheduledAt`: cópia da vaga no momento da oferta, para que o paciente veja a oferta sem ler a vaga
- `attemptNumber`
- `createdAt`, `expiresAt`, `resolvedAt` (nulo enquanto `PENDING`)
- `status`: `PENDING`, `ACCEPTED`, `DECLINED`, `EXPIRED`
- `selectionCriteria`: `matchedWindowStart`, `matchedWindowEnd` e `interestEnteredAt`, que explicam a seleção
- `eventId`, gerado uma vez e persistido antes da publicação
- `eventStatus`: `PENDING`, `PUBLISHED`, `RETRY_REQUIRED`
- `notificationStatus`: `NOT_SENT`, `SENT`, `RETRY_REQUIRED`, `FAILED`

Não haverá entidade separada de fila, analytics, consulta, prontuário, unidade completa ou eventos processados. O histórico de tentativas é formado pelas `SlotOffer` já encerradas; a seleção exclui `interestId` e `patientId` que já tenham sido tentados para o mesmo `slotId`.

### 7.2 Estados, transições e materialização da expiração

| Objeto | Estado inicial | Transições válidas | Condição verificável |
|---|---|---|---|
| `LiberatedSlot` | `AVAILABLE` | `AVAILABLE → OFFERED`, `OFFERED → AVAILABLE`, `OFFERED → RECOVERED` | O operador inicia `offer-next`; recusa ou expiração devolve a vaga a `AVAILABLE`; aceite dentro do prazo leva a `RECOVERED`. `RECOVERED` é final. |
| `WaitingInterest` | `WAITING` | `WAITING → OFFERED`, `OFFERED → WAITING`, `OFFERED → FULFILLED`, `WAITING → WITHDRAWN` | A oferta atual é a única tentativa pendente; recusa ou expiração libera o interesse para outras vagas, e aceite o torna `FULFILLED`. Enquanto estiver `OFFERED`, a retirada é rejeitada com `409 INTEREST_IN_OFFER`. `FULFILLED` e `WITHDRAWN` são finais. |
| `SlotOffer` | `PENDING` | `PENDING → ACCEPTED`, `PENDING → DECLINED`, `PENDING → EXPIRED` | O aceite exige `now < expiresAt`; recusa ou expiração encerra a tentativa; oferta encerrada não é reaberta. |

Não existe `CLOSED` no MVP. Uma vaga sem candidato compatível permanece `AVAILABLE`; seu encerramento operacional, se necessário, será uma evolução com comando, ator, motivo e auditoria próprios.

**Materialização da expiração.** Não há processo periódico. A transição `PENDING → EXPIRED` é aplicada por um passo único e idempotente da camada de aplicação, executado por toda operação que carrega uma oferta `PENDING` com `now >= expiresAt`: `offer-next`, aceite, recusa, `DELETE` do interesse da oferta, retry de notificação e as consultas `GET /v1/offers/me` e `GET /v1/slots/{slotId}`. O passo altera, na mesma operação atômica, a oferta para `EXPIRED` (com `resolvedAt = now`), o interesse de `OFFERED` para `WAITING` e a vaga de `OFFERED` para `AVAILABLE`, sempre por atualização condicional sobre `status = PENDING`. Se duas chamadas concorrentes tentarem materializar a mesma oferta, uma aplica e a outra observa o resultado já gravado. A oferta anterior nunca é reaberta. Em `offer-next`, o passo ocorre **antes** da verificação "há oferta pendente?" (regra 13 da seção 10).

### 7.3 Evento, notificação e idempotência

`OFFER_CREATED` é emitido depois da oferta ser persistida e antes de o caso de uso responder sucesso. O `eventId` é criado uma única vez, junto com a `SlotOffer`, e gravado com ela. O payload contém `eventId`, `eventType`, `offerId`, `slotId`, `patientId`, unidade, serviço, horário, `expiresAt` e o `email` de contato, que só existe para o adapter de notificação. O payload não contém diagnóstico, sintomas, prontuário, CPF, cartão SUS ou token. O e-mail não é gravado na oferta, no evento persistido nem em log.

**Dois estágios, dois status.**

| Estágio | Campo | Significado dos valores |
|---|---|---|
| 1. Publicação | `eventStatus` | `PENDING`: ainda não tentada. `PUBLISHED`: o publisher aceitou o evento (no adapter local, entregou ao consumidor local registrado). `RETRY_REQUIRED`: duas tentativas falharam. |
| 2. Notificação | `notificationStatus` | `NOT_SENT`: ainda não tentada. `SENT`: o `NotificationSender` confirmou o envio ou o registro da mensagem. `RETRY_REQUIRED`: duas tentativas falharam por erro temporário. `FAILED`: erro permanente, por exemplo e-mail em formato inválido; não admite retry. |

Regras do fluxo:

- O estágio 2 só começa depois de o estágio 1 estar `PUBLISHED`. Se a publicação ficar `RETRY_REQUIRED`, `notificationStatus` permanece `NOT_SENT`.
- Cada estágio tenta no máximo duas vezes, de forma síncrona, dentro de `offer-next`. A oferta continua `PENDING` e válida em qualquer falha, e a vaga nunca vira recuperada por causa de notificação.
- A fronteira de idempotência é o `eventId` da própria oferta. Cada estágio só roda se a atualização condicional sobre o status da oferta (`eventStatus <> PUBLISHED` ou `notificationStatus` diferente de `SENT` e `FAILED`) for aceita. O consumidor ignora um evento cuja oferta não esteja `PENDING`. Reentregar o mesmo `eventId` não republica nem reenvia.
- `POST /v1/offers/{offerId}/notification-retry` retoma a partir do primeiro estágio não concluído, em ordem, sempre com o mesmo `eventId`, e não repete um estágio já concluído. Se tudo já estiver concluído, a resposta é `200` sem nenhuma ação (`retriedStages` vazio). Para `FAILED`, retorna `409 NOTIFICATION_NOT_RETRYABLE`; para oferta que não esteja `PENDING`, retorna `409 OFFER_NOT_PENDING`.
- **Limitação declarada do MVP:** se o processo cair entre o envio externo e a gravação de `SENT`, o retry pode enviar a mensagem duas vezes (entrega ao menos uma vez). O adapter demonstrativo reduz o efeito mantendo em memória os `eventId` já registrados. Essa limitação aparece no relatório e no roteiro de demonstração.

### 7.4 Contrato mínimo de autorização

O token de demonstração é enviado como `Authorization: Bearer <token>` e resolvido na borda para um principal interno com `actorType`, `actorId` e, para operador, `unitId`. O domínio recebe o principal, não o token. A ordem de verificação é: autenticar (`401`), validar o tipo de ator para o endpoint (`403`), carregar o recurso (`404`), verificar a titularidade do recurso (`403`) e só então validar o estado (`409`). O corpo da requisição nunca contém `patientId`, `actorId` nem o `unitId` do operador.

### 7.5 Projeção física no DynamoDB (TASK-007)

Esta seção define a persistência AWS obrigatória posterior à demonstração local. O fake continua sendo a referência funcional, e o adapter DynamoDB deve reproduzir o comportamento observável dele.

**Problema.** A disponibilidade é declarada antes de existir qualquer vaga e pode cobrir várias datas. A busca de candidatos conhece unidade, serviço e horário da vaga, mas não conhece o paciente. Por isso a chave de consulta precisa ser derivada da data de cada janela e gravada na declaração.

**Projeção.** `WaitingInterest` é o registro canônico. Para cada data UTC que alguma janela da declaração intersecta, a escrita cria **uma** referência (`AvailabilityRef`) por data, na partição `AVAIL#{unitId}#{serviceCode}#{yyyy-MM-dd}`, com chave de ordenação `{enteredAt}#{interestId}`, em que `enteredAt` usa formato UTC de largura fixa `yyyy-MM-dd'T'HH:mm:ss.SSS'Z'` (sempre três casas de milissegundo), para que a ordem lexicográfica seja a ordem cronológica. A referência guarda `interestId`, `enteredAt` e as janelas da declaração. Ela não é entidade de domínio, só um índice físico derivado. Como o `enteredAt` é fixo e a ordenação é por chave, a ordem de espera sai da própria `Query`, com desempate por `interestId`.

**Limites da declaração (que mantêm a escrita pequena):** no máximo 5 janelas, cada uma com no máximo 7 dias, o que cobre no máximo 8 datas UTC por janela e, portanto, no máximo 40 referências. Com o registro canônico e o item de bloqueio de duplicidade, uma declaração grava no máximo 42 itens em uma única transação, abaixo do limite de itens de `TransactWriteItems`.

**Escrita e remoção.** Criação, retirada e aceite são transações:

- criar: registro canônico, item de bloqueio `ACTIVE#{patientId}#{unitId}#{serviceCode}` com condição de inexistência (garante a regra de uma entrada ativa equivalente e produz `DUPLICATE_ACTIVE_INTEREST`) e as referências;
- retirar (`WAITING → WITHDRAWN`): atualiza o canônico com condição de status `WAITING`, apaga o bloqueio e apaga as referências calculadas a partir das janelas do canônico;
- aceitar (`FULFILLED`): na mesma transação do aceite, apaga o bloqueio e as referências;
- recusa e expiração não mexem nas referências: o interesse volta a `WAITING` e continua elegível para outras vagas.

Como não há alteração parcial de disponibilidade no MVP, não existe "atualizar referências": o paciente retira e declara de novo, e perde a posição na ordem de espera. Isso é uma consequência aceita do recorte.

**Consulta de candidatos.** `Query` na partição `AVAIL#{unitId}#{serviceCode}#{data UTC de scheduledAt}`, em ordem crescente, com `Limit = 100`. As referências lidas são confirmadas com `BatchGetItem` no registro canônico, e o adapter aplica a filtragem de status `WAITING`, a exclusão de paciente/interesse já tentado na vaga e a contenção `start <= scheduledAt < end` usando o canônico. Nunca há `Scan`.

**O que o limite de 100 conta.** Conta **referências projetadas lidas por tentativa de `offer-next`**, antes de qualquer filtragem. Não conta apenas candidatos ativos nem apenas compatíveis. Se as 100 referências lidas não produzirem um candidato e a `Query` indicar que há mais itens, a resposta é `422 CANDIDATE_LIMIT_REACHED`, sem paginar para além do limite. O fake aplica a mesma semântica: considera somente interesses em `WAITING` ou `OFFERED` (as referências de `WITHDRAWN` e `FULFILLED` não existem no DynamoDB e não contam), ordena os que têm janela intersectando a data UTC de `scheduledAt` por `enteredAt` e `interestId`, e examina no máximo os 100 primeiros antes de filtrar.

**Demais padrões de acesso.**

| Necessidade | Chave |
|---|---|
| Vaga por `slotId` | `PK = SLOT#{slotId}`, `SK = META` |
| Vagas da unidade por período (métrica) | índice `GSI1`: `GSI1PK = UNIT#{unitId}`, `GSI1SK = SLOT#{createdAt}#{slotId}` |
| Oferta por `offerId` | `PK = OFFER#{offerId}`, `SK = META` |
| Ofertas de uma vaga (exclusão de já tentados, oferta pendente) | `GSI1PK = SLOT#{slotId}`, `GSI1SK = ATTEMPT#{attemptNumber}` (índice `GSI1` sobrecarregado) |
| Ofertas do paciente (`GET /v1/offers/me`) | índice `GSI2`: `GSI2PK = PATIENT#{patientId}`, `GSI2SK = {createdAt}#{offerId}` |
| Interesse por `interestId` | `PK = INTEREST#{interestId}`, `SK = META` |

Aceite e criação de oferta usam transação condicional sobre oferta, interesse e vaga. A tabela de demonstração é dedicada, nunca compartilhada com outros dados.

---

## 8. Fluxo principal demonstrável

1. O operador registra uma `LiberatedSlot` para uma unidade, serviço e horário que ficou disponível. Essa operação não faz matching automático.
2. O paciente registra uma `WaitingInterest` com unidade, serviço, intervalos de disponibilidade e e-mail de contato. Essa operação também não cria oferta.
3. O operador autorizado chama `POST /v1/slots/{slotId}/offer-next`. Esse é o gatilho explícito para a primeira oferta e para cada reoferta.
4. O sistema materializa qualquer oferta pendente vencida da vaga (seção 7.2) e só depois verifica se ainda existe oferta pendente válida.
5. O sistema consulta interesses `WAITING` da mesma unidade e serviço, verifica quais intervalos contêm o horário da vaga e exclui interesses e pacientes já tentados para o mesmo `slotId`.
6. Entre os compatíveis restantes, o sistema seleciona o primeiro pela ordem de espera definida por `enteredAt` e registra intervalo e momento de entrada como justificativa (`selectionCriteria`).
7. O sistema cria uma única `SlotOffer` com prazo, muda a vaga para `OFFERED`, muda o interesse para `OFFERED` e publica `OFFER_CREATED` depois da persistência.
8. O adapter de notificação registra ou envia a mensagem por e-mail, conforme a decisão de ambiente, sem incluir dados clínicos.
9. O paciente consulta a própria oferta e aceita ou recusa.
10. Um aceite antes de `expiresAt` atualiza oferta, interesse e vaga em uma operação atômica. O resultado é `ACCEPTED`, `FULFILLED` e `RECOVERED`, com `recoveredAt` preenchido.
11. Uma recusa encerra a tentativa atual, devolve o interesse a `WAITING`, devolve a vaga a `AVAILABLE` e permite ao operador chamar `offer-next` novamente. Se a oferta passar do prazo sem resposta, a próxima chamada de `offer-next` a materializa como `EXPIRED` (passo 4) e já procura a próxima pessoa na mesma chamada.
12. A nova seleção ignora toda pessoa já tentada para aquela vaga. Se não houver outro compatível, a vaga permanece `AVAILABLE` e a resposta traz `result = NO_COMPATIBLE_INTEREST`; a expiração materializada no passo 4 permanece gravada.
13. O operador consulta a métrica do período e vê a vaga como recuperada somente após o aceite válido.

---

## 9. Contratos HTTP

Os contratos abaixo são a especificação do MVP e a base dos critérios de TASK-002, TASK-008 e TASK-015. Mudanças exigem atualizar esta seção.

### 9.1 Convenções gerais

- Caminho base `/v1`; corpo e resposta em JSON UTF-8 (`Content-Type: application/json`).
- Todo instante é string ISO-8601 em UTC com sufixo `Z`, por exemplo `2030-01-15T14:30:00Z`.
- Autenticação por `Authorization: Bearer <token>` em todos os endpoints.
- Toda resposta traz o cabeçalho `X-Request-Id`: o valor recebido na requisição ou, na ausência, um valor gerado.
- Identificadores (`slotId`, `interestId`, `offerId`, `eventId`) são UUID em texto. `unitId` e `serviceCode` são códigos opacos de 3 a 40 caracteres em `[A-Za-z0-9_-]`; não existe catálogo de unidades ou serviços.
- Campos derivados do principal (`patientId`, `unitId` do operador) não são aceitos no corpo. Um corpo com campo desconhecido ou proibido retorna `400 VALIDATION_ERROR`.
- Datas e valores de resposta nunca contêm token, segredo, e-mail completo ou dado clínico. O e-mail é devolvido mascarado (por exemplo `m***@example.org`).

### 9.2 Formato de erro

Toda resposta de erro usa o mesmo envelope:

```json
{
  "error": {
    "code": "OFFER_EXPIRED",
    "message": "A oferta expirou em 2030-01-15T14:30:00Z.",
    "requestId": "b6f0c1c4-...",
    "details": [ { "field": "availabilityWindows[0].end", "issue": "deve ser posterior a start" } ]
  }
}
```

`details` existe somente em `VALIDATION_ERROR`. A mensagem não repete token, e-mail nem dado clínico.

| HTTP | `code` | Quando ocorre |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Corpo ou parâmetro inválido, campo desconhecido ou proibido, janela inválida, horário no passado. |
| 400 | `INVALID_PERIOD` | `from >= to`, instante mal formado ou período maior que 31 dias. |
| 400 | `INVALID_CURSOR` | Cursor malformado ou emitido para outro período ou outra unidade. |
| 401 | `UNAUTHENTICATED` | Token ausente ou inválido. |
| 403 | `FORBIDDEN` | Tipo de ator incorreto para o endpoint, ou recurso de outra pessoa ou de outra unidade. |
| 404 | `SLOT_NOT_FOUND`, `INTEREST_NOT_FOUND`, `OFFER_NOT_FOUND` | Identificador inexistente. |
| 409 | `DUPLICATE_ACTIVE_INTEREST` | O paciente já tem interesse ativo (`WAITING` ou `OFFERED`) para a mesma unidade e serviço. |
| 409 | `INTEREST_IN_OFFER` | `DELETE` de interesse `OFFERED`; a mensagem indica `POST /v1/offers/{offerId}/decline`. |
| 409 | `INTEREST_NOT_ACTIVE` | `DELETE` de interesse `FULFILLED`. |
| 409 | `OFFER_ALREADY_PENDING` | `offer-next` com oferta pendente ainda dentro do prazo. |
| 409 | `SLOT_NOT_AVAILABLE` | A vaga não está no estado exigido (por exemplo `RECOVERED`). |
| 409 | `OFFER_EXPIRED` | Aceite ou recusa com `now >= expiresAt`, ou oferta já materializada como `EXPIRED`. |
| 409 | `OFFER_ALREADY_RESOLVED` | Aceite de oferta `DECLINED`, ou recusa de oferta `ACCEPTED`. |
| 409 | `OFFER_NOT_PENDING` | Retry de notificação sobre oferta que não está `PENDING`. |
| 409 | `NOTIFICATION_NOT_RETRYABLE` | Retry com `notificationStatus = FAILED`. |
| 409 | `CONCURRENT_UPDATE` | A condição de atualização falhou três vezes seguidas durante `offer-next` por concorrência. |
| 422 | `CANDIDATE_LIMIT_REACHED` | As 100 referências lidas não produziram candidato e há mais itens (seção 7.5). |
| 500 | `INTERNAL_ERROR` | Falha inesperada, sem detalhe interno. |
| 501 | `NOT_IMPLEMENTED` | Somente durante a entrega incremental: rota presente, mas o comportamento depende de tarefa posterior (TASK-008 a TASK-012). Não existe na versão final do MVP. |

### 9.3 Endpoints

| Operação | Ator | Sucesso | Erros possíveis |
|---|---|---|---|
| `POST /v1/slots` | operador | `201` | 400, 401, 403 |
| `GET /v1/slots/{slotId}` | operador da unidade da vaga | `200` | 401, 403, 404 |
| `POST /v1/waiting-interests` | paciente | `201` | 400, 401, 403, 409 `DUPLICATE_ACTIVE_INTEREST` |
| `DELETE /v1/waiting-interests/{interestId}` | paciente titular | `204` sem corpo | 401, 403, 404, 409 `INTEREST_IN_OFFER` ou `INTEREST_NOT_ACTIVE` |
| `POST /v1/slots/{slotId}/offer-next` | operador da unidade da vaga | `201` oferta criada; `200` sem compatível | 401, 403, 404, 409 `OFFER_ALREADY_PENDING`, `SLOT_NOT_AVAILABLE` ou `CONCURRENT_UPDATE`, 422 |
| `GET /v1/offers/me` | paciente | `200` | 401, 403 |
| `POST /v1/offers/{offerId}/accept` | paciente titular | `200` | 401, 403, 404, 409 `OFFER_EXPIRED`, `OFFER_ALREADY_RESOLVED` ou `SLOT_NOT_AVAILABLE` |
| `POST /v1/offers/{offerId}/decline` | paciente titular | `200` | 401, 403, 404, 409 `OFFER_EXPIRED` ou `OFFER_ALREADY_RESOLVED` |
| `POST /v1/offers/{offerId}/notification-retry` | operador da unidade da oferta | `200` | 401, 403, 404, 409 `OFFER_NOT_PENDING` ou `NOTIFICATION_NOT_RETRYABLE` |
| `GET /v1/units/{unitId}/recovery-metrics` | operador da `unitId` | `200` | 400 `INVALID_PERIOD` ou `INVALID_CURSOR`, 401, 403 |

Operações idempotentes: `DELETE` de interesse já `WITHDRAWN` retorna `204`; aceite repetido de oferta `ACCEPTED` retorna `200` com o mesmo corpo; recusa repetida de oferta `DECLINED` retorna `200` com o mesmo corpo. A API não terá endpoints para criar consulta, montar agenda completa, pesquisar prontuário, alterar prioridade clínica, semear ou reiniciar dados.

### 9.4 Corpos de entrada e respostas

**`POST /v1/slots`** — corpo:

```json
{ "serviceCode": "CARDIO-CONSULTA", "scheduledAt": "2030-01-15T14:30:00Z", "releaseReason": "CANCELLATION" }
```

`scheduledAt` deve ser posterior a `now`. `unitId` vem do principal. Resposta `201` com cabeçalho `Location: /v1/slots/{slotId}` e corpo `Slot`: `slotId`, `unitId`, `serviceCode`, `scheduledAt`, `releaseReason`, `status = AVAILABLE`, `createdAt`, `updatedAt`, `recoveredAt = null`.

**`GET /v1/slots/{slotId}`** — resposta `200`: `Slot` mais `attempts` (número de ofertas já criadas) e `currentOffer` (resumo `offerId`, `attemptNumber`, `expiresAt`, `status`, `eventStatus`, `notificationStatus` da oferta `PENDING`, ou `null`).

**`POST /v1/waiting-interests`** — corpo:

```json
{
  "unitId": "ubs-demo-01",
  "serviceCode": "CARDIO-CONSULTA",
  "availabilityWindows": [ { "start": "2030-01-15T12:00:00Z", "end": "2030-01-15T20:00:00Z" } ],
  "notificationContact": { "email": "maria.demo@example.org" }
}
```

`patientId` vem do principal. `enteredAt` é do servidor. Resposta `201` com `Location: /v1/waiting-interests/{interestId}` e corpo `WaitingInterest`: `interestId`, `patientId`, `unitId`, `serviceCode`, `availabilityWindows`, `notificationContact.emailMasked`, `enteredAt`, `status = WAITING`.

**`DELETE /v1/waiting-interests/{interestId}`** — sem corpo. `204` quando o interesse está `WAITING` ou já `WITHDRAWN`. Antes de decidir, a operação materializa a expiração da oferta `PENDING` vencida desse interesse (seção 7.2); se isso devolver o interesse a `WAITING`, a retirada prossegue. Se o interesse estiver `OFFERED` com oferta dentro do prazo, retorna `409 INTEREST_IN_OFFER` sem alterar interesse, oferta ou vaga.

**`POST /v1/slots/{slotId}/offer-next`** — sem corpo (corpo vazio ou `{}`). O prazo vem da configuração (`expiresAt = createdAt + prazo padrão`). `201` quando cria a oferta:

```json
{
  "result": "OFFER_CREATED",
  "offer": {
    "offerId": "…", "slotId": "…", "interestId": "…", "patientId": "…", "attemptNumber": 2,
    "createdAt": "2030-01-15T10:00:00Z", "expiresAt": "2030-01-15T10:30:00Z", "status": "PENDING",
    "eventId": "…", "eventStatus": "PUBLISHED", "notificationStatus": "SENT"
  },
  "selection": {
    "unitId": "ubs-demo-01", "serviceCode": "CARDIO-CONSULTA",
    "matchedWindow": { "start": "2030-01-15T12:00:00Z", "end": "2030-01-15T20:00:00Z" },
    "interestEnteredAt": "2030-01-10T09:00:00Z", "candidatesEvaluated": 3
  },
  "expiredPreviousOffer": { "offerId": "…", "status": "EXPIRED" }
}
```

`expiredPreviousOffer` é `null` quando nenhuma oferta foi materializada nesta chamada. Falha de publicação ou de envio **não** muda o `201`: ela aparece em `eventStatus` e `notificationStatus`. Sem candidato, `200`:

```json
{ "result": "NO_COMPATIBLE_INTEREST", "slotId": "…", "slotStatus": "AVAILABLE", "candidatesEvaluated": 0, "expiredPreviousOffer": null }
```

**`GET /v1/offers/me`** — resposta `200`: `{ "offers": [ Offer ] }`, no máximo as 50 ofertas mais recentes do paciente, da mais nova para a mais antiga, sem paginação. Cada `Offer` traz `offerId`, `slotId`, `unitId`, `serviceCode`, `scheduledAt`, `attemptNumber`, `createdAt`, `expiresAt`, `status`. Não traz `eventId`, `eventStatus` nem `notificationStatus`, que são operacionais.

**`POST /v1/offers/{offerId}/accept`** — sem corpo. `200`: `{ "offerId", "status": "ACCEPTED", "slotId", "slotStatus": "RECOVERED", "interestStatus": "FULFILLED", "recoveredAt" }`. O aceite repetido devolve o mesmo corpo com o mesmo `recoveredAt`.

**`POST /v1/offers/{offerId}/decline`** — sem corpo. `200`: `{ "offerId", "status": "DECLINED", "slotId", "slotStatus": "AVAILABLE", "interestStatus": "WAITING" }`.

**`POST /v1/offers/{offerId}/notification-retry`** — sem corpo. `200`: `{ "offerId", "eventId", "eventStatus", "notificationStatus", "retriedStages": ["PUBLISH", "NOTIFY"] }`, com `retriedStages` listando só os estágios efetivamente repetidos (pode ser vazio).

**`GET /v1/units/{unitId}/recovery-metrics?from=…&to=…&limit=…&cursor=…`** — `from` e `to` obrigatórios (intervalo `[from, to)`, no máximo 31 dias); `limit` opcional (padrão 50, máximo 100); `cursor` opcional. `unitId` do caminho deve ser o do principal. Resposta `200`:

```json
{
  "unitId": "ubs-demo-01",
  "from": "2030-01-01T00:00:00Z",
  "to": "2030-02-01T00:00:00Z",
  "vagasLiberadas": 12,
  "vagasRecuperadas": 5,
  "taxaDeRecuperacao": 0.4167,
  "evidencias": [
    { "slotId": "…", "serviceCode": "CARDIO-CONSULTA", "scheduledAt": "…", "createdAt": "…", "status": "RECOVERED", "recoveredAt": "…", "attempts": 2, "countedAsRecovered": true }
  ],
  "page": { "limit": 50, "nextCursor": "eyJjIjoi…" }
}
```

`taxaDeRecuperacao` é decimal entre 0 e 1 com quatro casas, ou `null` quando `vagasLiberadas = 0`. Os três totais cobrem **todas** as vagas do período e não mudam entre páginas. `evidencias` são as vagas com `createdAt` em `[from, to)`, ordenadas por `createdAt` e `slotId`; o `cursor` é opaco, codifica o último par `(createdAt, slotId)` retornado e o período, e só pagina `evidencias`. `nextCursor` é `null` na última página. `countedAsRecovered` é `true` somente quando `status = RECOVERED` e `recoveredAt` está em `[from, to)`; uma vaga criada no período e recuperada depois dele aparece como evidência com `status = RECOVERED` e `countedAsRecovered = false`, e não entra em `vagasRecuperadas`. Os 100 de `limit` contam evidências e não têm relação com o limite de referências de candidatos.

---

## 10. Regras de negócio próprias

1. Uma disponibilidade só é compatível quando `unitId` e `serviceCode` forem iguais e `scheduledAt` estiver contido em uma janela declarada pelo paciente (`start <= scheduledAt < end`).
2. A compatibilidade não usa localização, distância, rota, transporte, condição clínica, urgência, diagnóstico, histórico ou pontuação oculta.
3. A seleção é a ordem de espera entre pacientes compatíveis, pelo menor `enteredAt`; empates usam `interestId` somente para tornar o resultado determinístico.
4. Uma mesma pessoa não pode manter duas entradas ativas (`WAITING` ou `OFFERED`) para a mesma unidade e serviço (`409 DUPLICATE_ACTIVE_INTEREST`).
5. Criar vaga ou disponibilidade não inicia oferta. Somente o operador da unidade da vaga pode executar `offer-next`.
6. Uma vaga pode ter no máximo uma oferta `PENDING`.
7. A seleção para um `slotId` exclui qualquer `interestId` ou `patientId` que já tenha aparecido em uma `SlotOffer` daquela vaga, inclusive tentativa recusada ou expirada.
8. A oferta sempre registra `expiresAt`. O aceite é válido somente quando `now < expiresAt`; em `now >= expiresAt`, a oferta é materializada como `EXPIRED` e a resposta é `409 OFFER_EXPIRED`.
9. Aceitar uma oferta dentro do prazo é idempotente para a mesma oferta. Repetir o aceite depois de `ACCEPTED` retorna o mesmo resultado sem nova recuperação.
10. A aceitação atualiza oferta, interesse e vaga em uma operação atômica. Se uma condição falhar, nenhuma das três alterações é aplicada e a API retorna `409 OFFER_ALREADY_RESOLVED` ou `409 SLOT_NOT_AVAILABLE` conforme a causa.
11. Uma tentativa de aceite concorrente que perder a condição de `PENDING` ou `OFFERED` retorna conflito e não altera a vaga para `RECOVERED`.
12. Recusar ou expirar encerra somente a oferta atual. A oferta anterior não pode ser reaberta.
13. **Expiração antes da reoferta.** Ao iniciar, `offer-next` materializa a oferta `PENDING` da vaga cujo `now >= expiresAt` (oferta `EXPIRED`, interesse `WAITING`, vaga `AVAILABLE`) **antes** de verificar se há oferta pendente. Uma chamada direta após o prazo, sem nenhuma outra operação intermediária, deve criar a nova oferta para outro compatível. Somente uma oferta `PENDING` ainda dentro do prazo gera `409 OFFER_ALREADY_PENDING`.
14. A reoferta só ocorre por novo `offer-next`, somente para outro paciente compatível e somente depois de a tentativa anterior estar encerrada.
15. Se não houver outro compatível, a vaga permanece `AVAILABLE` e o comando retorna `200` com `result = NO_COMPATIBLE_INTEREST`; nenhuma reserva é inventada.
16. A métrica conta uma vaga somente na transição válida `OFFERED → RECOVERED`, com aceite dentro do prazo, e conta cada `slotId` uma única vez. O cálculo de `vagasLiberadas`, `vagasRecuperadas` e `taxaDeRecuperacao` usa sempre o conjunto completo do período, nunca a página retornada; o cursor pagina apenas `evidencias`, no formato da seção 9.4.
17. O paciente acessa somente os próprios interesses e ofertas. O operador acessa somente vagas, ofertas operacionais e indicadores da própria unidade.
18. Falha de publicação ou de notificação não cancela a oferta nem conta a vaga como recuperada. Duas falhas de publicação deixam `eventStatus = RETRY_REQUIRED` e `notificationStatus = NOT_SENT`. Duas falhas temporárias de envio deixam `notificationStatus = RETRY_REQUIRED`. Erro permanente deixa `notificationStatus = FAILED`. As duas situações recuperáveis são reprocessadas por `notification-retry`.
19. Nenhum dado clínico é necessário para declarar disponibilidade, compatibilizar, ofertar ou notificar.
20. **Retirada durante oferta.** `DELETE /v1/waiting-interests/{interestId}` só retira um interesse em `WAITING` (ou já `WITHDRAWN`, de forma idempotente). Se o interesse estiver `OFFERED` e a oferta ainda estiver dentro do prazo, a API retorna `409 INTEREST_IN_OFFER`, não altera vaga, oferta nem interesse e a mensagem indica `POST /v1/offers/{offerId}/decline`. Recusa ou expiração é o único caminho para liberar essa tentativa; depois dela o paciente pode retirar o interesse.
21. Se a seleção perder uma condição de atualização por concorrência (por exemplo o interesse escolhido foi ofertado por outra vaga no mesmo instante), `offer-next` refaz a seleção até três vezes e, esgotadas, retorna `409 CONCURRENT_UPDATE`.

---

## 11. Requisitos funcionais e não funcionais

### Requisitos funcionais

- **RF-01:** permitir ao operador registrar uma vaga liberada com unidade (do principal), serviço, horário e motivo operacional.
- **RF-02:** permitir ao paciente declarar intervalos de disponibilidade e e-mail de contato, e retirar a declaração conforme as regras 4 e 20.
- **RF-03:** permitir ao operador iniciar a primeira oferta ou reoferta por comando explícito.
- **RF-04:** localizar somente interesses compatíveis, excluir pessoas já tentadas para a vaga e explicar intervalo e momento de entrada usados.
- **RF-05:** criar uma oferta única com prazo e impedir duas ofertas pendentes para a mesma vaga.
- **RF-06:** publicar `OFFER_CREATED` depois de persistir a oferta e registrar `eventStatus`.
- **RF-07:** notificar por e-mail ou adapter demonstrativo aprovado, sem dados clínicos, e registrar `notificationStatus`.
- **RF-08:** aceitar, recusar e expirar ofertas segundo as transições definidas, materializando a expiração conforme a seção 7.2.
- **RF-09:** reofertar de modo controlado quando a tentativa atual terminar sem aceite.
- **RF-10:** calcular a métrica de vagas recuperadas para o período UTC informado, com evidências paginadas.
- **RF-11:** aplicar autenticação de demonstração e autorização por ator e unidade sem acoplar o domínio ao provedor.
- **RF-12:** permitir ao operador reprocessar uma publicação ou notificação em `RETRY_REQUIRED`.
- **RF-13:** permitir preparar e reiniciar o conjunto de dados fictícios da demonstração sem endpoint administrativo.

### Requisitos não funcionais

- **RNF-01:** domínio e casos de uso não importam Quarkus, AWS SDK, API Gateway, DynamoDB ou classes de configuração; a dependência é `infra → application → domain`.
- **RNF-02:** a primeira implementação, a API demonstrável e a demonstração local usam adapters locais em memória; depois delas, a integração AWS e o deploy no ambiente de demonstração são obrigatórios conforme TASK-007, TASK-013 e TASK-020.
- **RNF-03:** no adapter DynamoDB, candidatos são consultados por `Query` em chave conhecida (seção 7.5), nunca por `Scan` no caminho principal.
- **RNF-04:** no adapter DynamoDB, o limite de 100 conta referências projetadas lidas por tentativa, antes da filtragem; ao atingi-lo sem concluir a busca, a API retorna `422 CANDIDATE_LIMIT_REACHED`. O fake tem a mesma semântica observável.
- **RNF-05:** a limitação de 100 nunca é escondida: ela aparece no contrato, nos testes e no relatório.
- **RNF-06:** aceite, criação de oferta e materialização da expiração usam atualização condicional ou transação para preservar consistência.
- **RNF-07:** repetição de aceite, de recusa, de publicação e de notificação é idempotente nas fronteiras definidas na seção 7.3.
- **RNF-08:** logs contêm identificadores operacionais e `requestId`, sem tokens, e-mails completos ou dados clínicos.
- **RNF-09:** permissões futuras de IAM seguem privilégio mínimo; o adapter de notificação não recebe acesso ao banco sem necessidade.
- **RNF-10:** a solução é demonstrável por API e não depende de frontend.
- **RNF-11:** testes provam as regras do domínio com fakes antes de exigir serviços AWS.
- **RNF-12:** todas as respostas de erro seguem o envelope da seção 9.2.

---

## 12. Épicos, tarefas priorizadas e critérios de aceitação

A prioridade `P0` é necessária para provar o núcleo. `P1` completa a API demonstrável, a qualidade, a demonstração local, a infraestrutura AWS e a publicação da fase. `P2` cobre a persistência AWS posterior à demonstração local; SNS e SES permanecem extensões condicionais. A ordem de execução está na seção 13; os números das tarefas não indicam ordem.

### ÉPICO 1 — Produto e contratos (P0)

#### TASK-001 — Consolidar problema, personas, escopo e hipótese

- **Prioridade:** P0
- **Dependências:** nenhuma
- **Descrição:** registrar a direção do Vaga Certa SUS, o problema de vaga liberada, a proposta de valor, os dois atores de negócio e os limites do MVP.
- **Critérios de aceitação:**
  - [ ] O documento usa `Vaga Certa SUS` como nome oficial.
  - [ ] O problema descreve recuperação de vagas liberadas, sem agenda genérica.
  - [ ] Paciente e operador da unidade têm responsabilidades e limites explícitos.
  - [ ] O não escopo contém frontend, triagem, diagnóstico, dados clínicos e demais exclusões deste backlog.
  - [ ] O impacto é medido por vagas recuperadas, sem prometer resultado não validado.

#### TASK-002 — Fechar modelo, estados, evento, métrica e contratos HTTP

- **Prioridade:** P0
- **Dependências:** TASK-001
- **Descrição:** transformar o fluxo em contratos implementáveis: gatilho de cada tentativa, exclusão de pessoas já tentadas, prazo exato, materialização da expiração, retirada de interesse, estágios de evento e notificação, métrica reproduzível e contratos HTTP completos das seções 7 a 10.
- **Critérios de aceitação:**
  - [ ] `POST /v1/slots` e `POST /v1/waiting-interests` não iniciam oferta automaticamente.
  - [ ] `POST /v1/slots/{slotId}/offer-next` é o único gatilho da primeira oferta e da reoferta.
  - [ ] A seleção exclui interesses e pacientes já ofertados para o mesmo `slotId`.
  - [ ] O modelo não usa `CLOSED` no MVP e todas as transições restantes têm condição verificável.
  - [ ] O aceite exige `now < expiresAt`, com UTC, `Clock` injetável e `409 OFFER_EXPIRED` na fronteira.
  - [ ] A seção 7.2 define que `offer-next` materializa a oferta vencida antes de verificar oferta pendente.
  - [ ] O `DELETE` de interesse `OFFERED` tem resposta e justificativa definidas (`409 INTEREST_IN_OFFER`).
  - [ ] `eventStatus` e `notificationStatus` têm valores, significados e a fronteira de idempotência por `eventId` descritos.
  - [ ] A métrica define `[from,to)`, os timestamps, a contagem única por `slotId`, o cálculo sobre todo o período e o cursor só para `evidencias`.
  - [ ] Cada endpoint tem ator, corpo de entrada, campos derivados do principal, resposta de sucesso, código HTTP de sucesso e erros possíveis; o envelope de erro é único.
  - [ ] Há respostas distintas para entrada inválida, não autenticado, não autorizado, inexistente, conflito, prazo expirado, limite de candidatos e ausência de compatível.

### ÉPICO 2 — Fundação Quarkus e arquitetura (P0)

#### TASK-003 — Criar o serviço Quarkus mínimo

- **Prioridade:** P0
- **Dependências:** TASK-002
- **Ponto de partida técnico:** depois que os contratos de TASK-002 estiverem fechados, esta é a primeira tarefa de implementação. Ela cria somente a fundação executável e verificável do MVP; não implementa ainda as regras de negócio, a persistência AWS ou a infraestrutura de implantação.
- **Descrição:** criar um projeto Maven multi-module em Java 17 com um parent e exatamente um módulo filho, `vaga-service`, usando Quarkus 3.8.4 centralizado no parent. O módulo deve estabelecer um package root único e coerente, a árvore `domain`/`application`/`infra`, a configuração local segura e a verificação automatizada da Clean Architecture para receber as tarefas seguintes.
- **Estrutura mínima esperada:**
  ```text
  pom.xml
  vaga-service/
    pom.xml
    src/main/java/com/fiap/vagacerta/
      domain/
      application/
      infra/
    src/main/resources/
      application.properties
    src/test/java/com/fiap/vagacerta/
  ```
  O package root pode ser ajustado antes da implementação, mas deve ser único, documentado e usado de forma consistente em `main` e `test`; a referência acima segue o padrão de package da fase 4. Não criar módulos Maven adicionais para domínio, notificação, API ou adapters.
- **Dependências Maven:** declarar somente as dependências necessárias para a fundação e para os testes desta etapa, com cada dependência justificada no `pom.xml`. Quarkus 3.8.4, plugins e versões compartilhadas ficam centralizados no parent; dependências de AWS, DynamoDB, SNS, SES ou outros adapters entram somente nas tarefas que as exigirem e não são pré-requisito desta fundação.
- **Configuração e execução:** manter `src/main/resources/application.properties` como base e declarar os perfis Quarkus `test`, `dev` e `demo` com valores explícitos e seguros. A execução local deve usar uma porta definida e documentada, com `8080` como referência, sem tokens, credenciais, endpoints privados ou outros segredos versionados. O README deve explicar pré-requisitos, uso do Maven ou do Maven Wrapper, seleção de perfil, porta local e o comando de verificação. Adicionar o Maven Wrapper (`mvnw`, `mvnw.cmd` e `.mvn/wrapper`) se a configuração Maven for compatível. O `.gitignore` deve excluir `target/`, artefatos de IDE e arquivos de configuração local que possam conter segredos, sem esconder código, testes ou arquivos do wrapper.
- **Critérios de aceitação:**
  - [ ] O parent Maven tem packaging `pom` e contém exatamente o módulo `vaga-service`; não há outro módulo no reactor da primeira prova.
  - [ ] Java 17, Quarkus 3.8.4 e as versões de plugins compartilhadas ficam centralizados no parent, sem duplicação desnecessária no módulo.
  - [ ] O package root é único e coerente, e a árvore de produção contém `domain`, `application` e `infra`; os testes ficam em `vaga-service/src/test` com a mesma raiz lógica.
  - [ ] A dependência estrutural é verificável como `infra → application → domain`; `domain` não importa `application` ou `infra`, `application` não importa `infra` e o domínio não contém anotações de framework ou persistência.
  - [ ] `application.properties` e os perfis `test`, `dev` e `demo` existem, usam a porta local documentada e não contêm segredos; a configuração de `demo` mantém a execução local independente de AWS real.
  - [ ] O `.gitignore` cobre os artefatos de build, IDE e configuração local sensível; o README permite iniciar e verificar o serviço a partir de um clone limpo.
  - [ ] O Maven Wrapper é versionado quando compatível com o projeto e executa os mesmos comandos documentados; quando não for compatível, a decisão e o comando Maven suportado ficam registradas no README.
  - [ ] Há um teste de arquitetura em `src/test` com ArchUnit ou verificação equivalente que falha quando a direção de dependência é violada e confirma o isolamento do domínio.
  - [ ] A notificação permanece uma porta com adapter demonstrativo no próprio `vaga-service`; não há segundo serviço obrigatório nesta etapa.
  - [ ] A partir da raiz, `mvn clean verify` (ou o Maven Wrapper equivalente, quando adotado) termina com sucesso, compila o parent e `vaga-service`, executa os testes unitários e o teste de isolamento arquitetural, sem exigir AWS, credenciais ou infraestrutura externa.
  - [ ] Um `run.sh` simples e versionado na raiz oferece comandos para dependências, build, testes, validação local, `sam validate`, ajuda e os comandos operacionais consumidos por CI/CD, sempre direcionados ao único `vaga-service`; ele não cria módulos nem serviços adicionais.
  - [ ] O resultado verificável da tarefa é: reactor com somente `vaga-service`, compilação em Java 17, Quarkus 3.8.4 resolvido pelo parent, teste arquitetural verde e processo local iniciado na porta documentada pelo README.

#### TASK-004 — Definir portas, casos de uso e principal interno

- **Prioridade:** P0
- **Dependências:** TASK-003
- **Descrição:** criar portas para vagas, disponibilidades, ofertas, relógio, publicação, notificação e autenticação externa, além do principal interno usado pela autorização.
- **Critérios de aceitação:**
  - [ ] O domínio e a aplicação não importam classes de `infra`.
  - [ ] Há portas para vagas, disponibilidades, ofertas e operação atômica de aceite.
  - [ ] Há porta para `EventPublisher`, `NotificationSender` e `Clock`.
  - [ ] O principal interno contém identificador, ator e unidade autorizada, sem referência a JWT, Cognito ou token.
  - [ ] A composição dos adapters ocorre fora do domínio.

### ÉPICO 3 — Domínio da recuperação (P0)

#### TASK-005 — Implementar entidades e transições puras

- **Prioridade:** P0
- **Dependências:** TASK-002 e TASK-004
- **Descrição:** implementar as três entidades, validações de campos e transições de estado sem framework.
- **Critérios de aceitação:**
  - [ ] Vaga exige unidade, serviço e horário válidos e inicia em `AVAILABLE`.
  - [ ] Disponibilidade exige de 1 a 5 janelas válidas (`start < end`, duração máxima de 7 dias, `end` no futuro), unidade, serviço e e-mail de contato.
  - [ ] Oferta exige vaga, interesse, tentativa e `expiresAt` e inicia em `PENDING` com `eventStatus = PENDING` e `notificationStatus = NOT_SENT`.
  - [ ] Timestamps usam `Instant` em UTC e o relógio é injetável nos casos de uso.
  - [ ] Transições inválidas são rejeitadas pelo domínio.
  - [ ] Não há regra clínica, histórico médico ou reordenação manual.

#### TASK-006 — Implementar gatilho, compatibilidade, ordem de espera, expiração e reoferta

- **Prioridade:** P0
- **Dependências:** TASK-005
- **Descrição:** implementar com repositórios fake em memória o comando `offer-next`, o filtro de compatibilidade, a seleção por ordem de espera, o prazo, o aceite, a recusa, a materialização da expiração, a retirada de interesse, a reoferta sem repetir pessoa e o caso de uso de consulta da métrica de recuperação (RF-10) sobre o repositório em memória. Os repositórios em memória são os adapters que sustentam a API demonstrável (TASK-008).
- **Critérios de aceitação:**
  - [ ] Criar vaga ou disponibilidade isoladamente não cria oferta.
  - [ ] `offer-next` seleciona somente mesma unidade, mesmo serviço e janela contendo `scheduledAt`.
  - [ ] A seleção entre compatíveis usa `enteredAt`, desempata por `interestId` e explica o critério.
  - [ ] Duplicidade de interesse ativo é rejeitada.
  - [ ] Existe no máximo uma oferta pendente por vaga.
  - [ ] Interesses e pacientes presentes em ofertas anteriores da vaga são excluídos, inclusive após recusa ou expiração.
  - [ ] Aceite válido antes do prazo atualiza oferta, interesse e vaga de forma consistente.
  - [ ] Aceite em `expiresAt` ou depois retorna `OFFER_EXPIRED` e não recupera a vaga.
  - [ ] Recusa e expiração encerram a oferta e permitem nova tentativa somente para outra pessoa compatível.
  - [ ] **Teste de expiração direta:** com relógio fixo, criar oferta, avançar o relógio para `expiresAt`, chamar `offer-next` sem nenhuma outra operação e verificar que a oferta anterior fica `EXPIRED`, o interesse volta a `WAITING`, a vaga passa por `AVAILABLE` e uma nova oferta é criada para outra pessoa, sem `OFFER_ALREADY_PENDING`.
  - [ ] Com a oferta pendente ainda dentro do prazo (`now < expiresAt`), `offer-next` retorna `OFFER_ALREADY_PENDING`.
  - [ ] Sem outro compatível após a materialização, o resultado é `NO_COMPATIBLE_INTEREST` e a oferta expirada permanece `EXPIRED`.
  - [ ] Retirada de interesse `WAITING` funciona e é idempotente; retirada de interesse `OFFERED` dentro do prazo retorna `INTEREST_IN_OFFER` sem mudar nenhum objeto; depois da recusa ou da expiração a retirada é aceita.
  - [ ] O repositório fake de disponibilidades considera só interesses `WAITING` e `OFFERED` e examina no máximo 100 por tentativa antes de filtrar e sinaliza `CANDIDATE_LIMIT_REACHED` na semântica da seção 7.5.
  - [ ] Aceite repetido, aceite fora do prazo, ausência de candidato e concorrência têm resultados previsíveis.
  - [ ] A métrica só conta uma recuperação após aceite válido.
  - [ ] Existe o caso de uso de consulta da métrica (RF-10) sobre o repositório em memória: totais sobre todo o período `[from, to)` e `evidencias` paginadas por cursor `(createdAt, slotId)`, conforme a seção 9.4. TASK-008 apenas o expõe por HTTP, e TASK-007 o reimplementa no DynamoDB.

### ÉPICO 4 — API local protegida e dados de demonstração (P1)

Estas tarefas usam os adapters em memória da TASK-006. Nenhuma depende do DynamoDB.

#### TASK-008 — Implementar a API HTTP local

- **Prioridade:** P1
- **Dependências:** TASK-002, TASK-004 e TASK-006; sem dependência de TASK-007
- **Descrição:** expor os contratos da seção 9 em um Quarkus local, compondo o domínio com os repositórios fake/em memória e deixando regras e autorização nos casos de uso. A API executa o fluxo completo sem DynamoDB e sem AWS. A adaptação para API Gateway e Lambda é parte de TASK-013.
- **Critérios de aceitação:**
  - [ ] Os endpoints do fluxo principal são exercitáveis por curl, Postman ou Swagger contra a API local.
  - [ ] Cada endpoint do fluxo principal devolve o código de sucesso, o corpo e o cabeçalho definidos na seção 9; `X-Request-Id` está presente em toda resposta.
  - [ ] Para os pontos que dependem de tarefas posteriores, TASK-008 entrega só o contrato presente (rota, formato do corpo e do erro): `notification-retry` e os campos `eventStatus` e `notificationStatus` ficam completos em TASK-010 a TASK-012, e `401` e `403` ficam completos em TASK-009. Até lá, essas rotas respondem `501 NOT_IMPLEMENTED` no envelope da seção 9.2 e esse código não entra nos critérios de aceite do MVP.
  - [ ] Corpos com `patientId`, `unitId` de operador ou campos desconhecidos retornam `400 VALIDATION_ERROR`.
  - [ ] `offer-next` é chamado explicitamente pelo operador e a resposta distingue `201 OFFER_CREATED` de `200 NO_COMPATIBLE_INTEREST`.
  - [ ] Handler não implementa compatibilidade, ordenação ou transição de estado.
  - [ ] Todo erro segue o envelope da seção 9.2, com os códigos e status do catálogo.
  - [ ] Respostas e logs não expõem tokens, segredos, e-mails completos ou dados clínicos.
  - [ ] A documentação do contrato (OpenAPI ou a seção 9 atualizada) corresponde ao comportamento real.

#### TASK-009 — Aplicar autorização da demonstração

- **Prioridade:** P1
- **Dependências:** TASK-004 e TASK-008
- **Descrição:** resolver bearer tokens de demonstração a partir de configuração externa e aplicar as regras de ator e unidade na borda e nos casos de uso, sobre os adapters locais.
- **Critérios de aceitação:**
  - [ ] O mapa de tokens da demonstração vem de variável de ambiente ou arquivo local não versionado.
  - [ ] Paciente acessa somente seus interesses e ofertas.
  - [ ] Operador registra vagas, inicia ofertas, reprocessa notificações e consulta indicadores somente da própria unidade.
  - [ ] Requisição sem token ou com token inválido retorna `401`.
  - [ ] Tipo de ator incorreto, acesso a outra pessoa ou a outra unidade retorna `403`, na ordem de verificação da seção 7.4.
  - [ ] Testes cobrem acesso permitido, oferta alheia, unidade diferente e ator incorreto.

#### TASK-017 — Preparar fixtures, seed e reset dos dados fictícios

- **Prioridade:** P1
- **Dependências:** TASK-008 e TASK-009
- **Descrição:** tornar a demonstração repetível sem criar entidade de usuário, serviço separado nem endpoint administrativo. Os principais fictícios vêm de configuração local; os dados de negócio são criados por um roteiro de chamadas; o reset do adapter local é reiniciar o processo.
- **Critérios de aceitação:**
  - [ ] Um perfil de demonstração carrega, de arquivo local não versionado (com um exemplo versionável contendo só valores fictícios e referências a variáveis de ambiente), os principais: um operador da unidade `ubs-demo-01`, três pacientes (`paciente-demo-a`, `paciente-demo-b`, `paciente-demo-c`) e um operador de outra unidade (`ubs-demo-02`) para a prova de `403`.
  - [ ] Nenhum token, e-mail real ou dado pessoal real aparece em arquivo versionado ou em documentação; e-mails usam o domínio reservado `example.org`.
  - [ ] Há um roteiro de preparação com chamadas curl/Postman em ordem fixa: o paciente A declara primeiro, depois B, depois C com janela que não contém o horário da vaga, de modo que a ordem de espera e o filtro de compatibilidade fiquem demonstráveis; datas são geradas relativas ao dia da execução.
  - [ ] O perfil de demonstração aceita um prazo de oferta curto e configurável, para mostrar a expiração sem alterar código.
  - [ ] O perfil de demonstração aceita uma configuração de falha forçada do publisher local (por exemplo `DEMO_FORCE_PUBLISH_FAILURE=true`), para demonstrar `eventStatus = RETRY_REQUIRED` e o retry manual sem criar endpoint administrativo. A configuração só existe no perfil de demonstração e fica desligada por padrão.
  - [ ] O reset consiste em reiniciar o processo (estado em memória) e repetir o roteiro; o procedimento está escrito e foi executado duas vezes seguidas com o mesmo resultado.
  - [ ] Não existe endpoint de seed ou reset na API.
  - [ ] No ambiente AWS obrigatório, o reset usa uma tabela dedicada de demonstração, nunca uma tabela compartilhada, e não usa `Scan`.

### ÉPICO 5 — Evento e notificação (P1)

#### TASK-010 — Persistir e publicar `OFFER_CREATED`

- **Prioridade:** P1
- **Dependências:** TASK-006, TASK-008 e TASK-009; publisher local e repositório em memória
- **Descrição:** publicar a oferta criada depois da persistência, com `eventId` gravado na oferta, duas tentativas, `eventStatus` separado de `notificationStatus` e idempotência por `eventId` conforme a seção 7.3.
- **Critérios de aceitação:**
  - [ ] A persistência da oferta, com `eventId`, ocorre antes da publicação.
  - [ ] O evento tem `eventId`, `eventType` e identificadores operacionais.
  - [ ] O payload não contém dados clínicos, tokens ou segredos, e o e-mail não é persistido nem registrado em log.
  - [ ] O publisher tenta duas vezes e marca `eventStatus = PUBLISHED` ou `RETRY_REQUIRED`, sem alterar `notificationStatus`.
  - [ ] A oferta não é apagada e continua `PENDING` quando a publicação falha.
  - [ ] O comando de retry manual recupera `eventStatus = RETRY_REQUIRED` com o mesmo `eventId` e não republica um evento `PUBLISHED`.
  - [ ] O publisher local aceita a falha forçada definida em TASK-017, usada nos testes e na demonstração.
  - [ ] O adapter e a serialização têm teste de contrato.

#### TASK-011 — Enviar e-mail pelo adapter aprovado

- **Prioridade:** P1
- **Dependências:** TASK-010; decisão pendente sobre o ambiente final
- **Descrição:** receber `OFFER_CREATED` no consumidor local e chamar `NotificationSender`; SES só entra se for aprovado para a demonstração final.
- **Critérios de aceitação:**
  - [ ] O estágio de notificação só começa com `eventStatus = PUBLISHED`.
  - [ ] Evento inválido é rejeitado sem envio.
  - [ ] Mensagem contém somente unidade, serviço, horário, prazo e instrução operacional.
  - [ ] Reentrega do mesmo `eventId` não gera envio duplicado.
  - [ ] Duas falhas temporárias mantêm a oferta e registram `notificationStatus = RETRY_REQUIRED`; erro permanente registra `FAILED`.
  - [ ] O adapter demonstrativo permite mostrar a notificação sem depender de SES; SES permanece uma extensão condicional que não bloqueia o deploy AWS obrigatório.
  - [ ] Qualquer role futura de notificação tem somente as permissões necessárias.

#### TASK-012 — Tratar falhas, retry e idempotência

- **Prioridade:** P1
- **Dependências:** TASK-010 e TASK-011
- **Descrição:** implementar `notification-retry`, a distinção entre erro temporário e permanente, a duplicidade e os logs seguros, sem scheduler ou broker adicional.
- **Critérios de aceitação:**
  - [ ] Está definido que a segunda falha de um estágio gera `RETRY_REQUIRED` e que o estágio seguinte não começa se o anterior não concluiu.
  - [ ] O retry é autorizado ao operador da unidade, retoma do primeiro estágio não concluído e devolve `retriedStages`.
  - [ ] Retry com tudo concluído retorna `200` com `retriedStages` vazio; com `FAILED` retorna `409 NOTIFICATION_NOT_RETRYABLE`; com oferta fora de `PENDING` retorna `409 OFFER_NOT_PENDING`.
  - [ ] Duplicidade de evento, aceite e notificação tem teste.
  - [ ] A limitação "envio externo concluído e `SENT` não gravado" está documentada e o adapter demonstrativo a mitiga por `eventId` em memória.
  - [ ] Logs usam `requestId`, `eventId`, `slotId` e `offerId`, sem dados sensíveis.

### ÉPICO 6 — Qualidade, demonstração e entrega (P1)

#### TASK-014 — Executar demonstração ponta a ponta local

- **Prioridade:** P1
- **Dependências:** TASK-006, TASK-008, TASK-009, TASK-010, TASK-011, TASK-012 e TASK-017; a prova local usa adapters locais e antecede TASK-007, TASK-013 e TASK-020
- **Descrição:** demonstrar com dados fictícios, sobre a API local, uma vaga liberada, compatibilidade, oferta, notificação, aceite, recusa, expiração, reoferta e métrica. Depois da prova local, o roteiro de negócio é usado como base dos smoke tests do ambiente AWS em TASK-013 e TASK-020.
- **Critérios de aceitação:**
  - [ ] O ambiente é preparado e reiniciado pelo procedimento da TASK-017.
  - [ ] Operador autenticado registra uma vaga da própria unidade sem iniciar oferta automática.
  - [ ] Três pacientes declaram janelas, mas somente os compatíveis entram na ordem de espera.
  - [ ] O operador chama `offer-next` e a primeira oferta mostra `selection` e `expiresAt`.
  - [ ] Uma recusa encerra a primeira tentativa; em uma segunda execução, o prazo curto vence e o `offer-next` seguinte materializa a expiração e reoferta na mesma chamada.
  - [ ] A segunda chamada de `offer-next` escolhe outra pessoa compatível e não repete a primeira.
  - [ ] `DELETE` de interesse durante oferta pendente retorna `409 INTEREST_IN_OFFER`.
  - [ ] Aceite válido termina com vaga `RECOVERED`, `recoveredAt` preenchido e métrica incrementada.
  - [ ] Aceite em `expiresAt` falha com `409 OFFER_EXPIRED`.
  - [ ] Dois aceites concorrentes não recuperam a mesma vaga duas vezes.
  - [ ] Falha de publicação, induzida pela configuração de falha forçada da TASK-017, deixa `eventStatus = RETRY_REQUIRED` e o retry manual é demonstrado.
  - [ ] Nenhuma rota do fluxo principal responde `501 NOT_IMPLEMENTED` na demonstração final.
  - [ ] A consulta de métrica usa `from` e `to`, apresenta numerador, denominador e taxa sobre o período inteiro e mostra a página de evidências com `nextCursor` quando houver mais de uma página.
  - [ ] Acesso indevido retorna `403`; token ausente retorna `401`.

#### TASK-015 — Testar domínio, aplicação, adapters e segurança

- **Prioridade:** P1
- **Dependências:** TASK-005, TASK-006, TASK-008, TASK-009, TASK-010, TASK-011, TASK-012 e TASK-017
- **Descrição:** cobrir os riscos relevantes com JUnit 5, Mockito quando adequado e fakes para domínio, casos de uso e API local. Os testes do adapter DynamoDB pertencem a TASK-007.
- **Critérios de aceitação:**
  - [ ] Há testes para estados válidos e inválidos das três entidades.
  - [ ] Há testes para unidade, serviço, janela, ordem de espera, ausência de compatível, limite de 100 referências no fake e duplicidade.
  - [ ] Há teste explícito de que criar vaga ou disponibilidade não dispara oferta.
  - [ ] Há testes para gatilho `offer-next`, aceite, fronteira de prazo, recusa, expiração e reoferta sem repetição.
  - [ ] Há teste de `offer-next` chamado diretamente após o prazo sem outra operação intermediária (materialização antes da regra de oferta pendente).
  - [ ] Há testes de `DELETE` de interesse em `WAITING`, `OFFERED` dentro do prazo, `OFFERED` vencido, `WITHDRAWN` e `FULFILLED`.
  - [ ] Há testes para idempotência, atomicidade, falha condicional e concorrência de aceite.
  - [ ] Há testes de autorização entre pacientes, unidade correta, unidade diferente e ator incorreto.
  - [ ] Há testes do contrato HTTP: código de sucesso, corpo e envelope de erro por endpoint.
  - [ ] Há testes da métrica: totais iguais em todas as páginas, `countedAsRecovered = false` para vaga criada no período e recuperada depois dele, cursor válido, `INVALID_CURSOR`, `INVALID_PERIOD` e `taxaDeRecuperacao = null` com denominador zero.
  - [ ] Há testes de contrato do evento, de duas falhas de publicação, do `notification-retry` e do estado `FAILED`.
  - [ ] `mvn clean verify` passa sem exigir AWS real para os testes unitários.

#### TASK-019 — Implantar CI, Sonar e Quality Gate

- **Prioridade:** P1
- **Dependências:** TASK-003, TASK-015 e documentação dos comandos do runner; deve estar concluída antes de TASK-020
- **Descrição:** configurar o ciclo de integração contínua da fase com GitHub Actions, build Maven, testes, JaCoCo, análise SonarCloud ou SonarQube e Quality Gate obrigatório. O CI deve validar pull requests e pushes relevantes para `develop`, bloquear o merge quando o gate falhar e manter secrets e configuração sem credenciais no código.
- **Critérios de aceitação:**
  - [ ] O workflow executa em pull requests e em pushes para `develop`, usando Java 17 e Maven ou o Maven Wrapper do projeto.
  - [ ] O pipeline executa build, testes unitários e de arquitetura e falha quando qualquer etapa falhar.
  - [ ] JaCoCo gera relatório de cobertura e o relatório é consumido pela análise Sonar.
  - [ ] A análise SonarCloud ou SonarQube avalia bugs, vulnerabilidades, code smells, duplicação e cobertura, com configuração documentada.
  - [ ] O Quality Gate é aguardado e o pipeline falha quando o gate não passa; a proteção de branch bloqueia o merge nessa situação.
  - [ ] Tokens do Sonar e demais secrets são configurados no GitHub Actions Environment ou nos secrets do repositório, nunca no código, no backlog ou nos logs.
  - [ ] O workflow usa permissões mínimas e não grava credenciais AWS estáticas; qualquer configuração AWS futura usa o mecanismo de identidade definido para o ambiente.
  - [ ] O `run.sh` da TASK-003 documenta os comandos locais equivalentes e a diferença entre validação local e CI.
  - [ ] A documentação registra como consultar artefatos, cobertura, análise e resultado do Quality Gate sem expor secrets.

#### TASK-016 — Preparar documentação e roteiro de avaliação

- **Prioridade:** P1
- **Dependências:** TASK-001, TASK-002, TASK-009, TASK-014 e TASK-019
- **Descrição:** organizar relatório, diagrama, links, aprendizados, limitações e os dois roteiros exigidos pelo PDF, distinguindo o que foi demonstrado localmente, o que foi publicado na AWS e o que permanece como evolução condicional, como SNS e SES.
- **Critérios de aceitação:**
  - [ ] O relatório contém os sete itens obrigatórios do PDF: resumo executivo, problema identificado, descrição da solução, processo de desenvolvimento, detalhes técnicos (com diagrama simples da arquitetura), links úteis (inclusive o repositório de código) e aprendizados e próximos passos.
  - [ ] O processo de desenvolvimento descreve apenas as etapas realmente executadas, sem inventar oficinas ou pesquisas.
  - [ ] O pitch de até oito minutos segue a estrutura sugerida: introdução com a equipe (nome e função) e o problema (cerca de 1 min), solução e diferencial (cerca de 3 min), impacto com casos de uso (cerca de 2 min) e próximos passos (cerca de 2 min).
  - [ ] O vídeo do MVP de até oito minutos mostra a API local ponta a ponta com dados fictícios, usando curl, Postman ou Swagger, e destaca os pontos-chave.
  - [ ] A demonstração mostra o gatilho explícito, a primeira tentativa, a recusa ou expiração, a reoferta sem repetição, o aceite e a métrica.
  - [ ] O material informa o que não foi implementado, incluindo SES e SNS se permanecerem condicionais, e registra a implantação AWS obrigatória, conforme a execução de TASK-013 e TASK-020.
  - [ ] A arquitetura, os estados, a autorização, a privacidade, a limitação de 100 referências, a limitação da entrega ao menos uma vez e as evidências de qualidade e publicação estão documentadas.
  - [ ] O material deixa claro que o MVP não faz triagem, diagnóstico, prontuário ou integração nacional.

#### TASK-018 — Montar e verificar o pacote de entrega do PDF

- **Prioridade:** P1
- **Dependências:** TASK-014 e TASK-016; decisões de repositório e equipe resolvidas, com evidências de TASK-019 e TASK-020
- **Descrição:** produzir o documento exigido pelo PDF e verificar que o avaliador consegue abrir todos os materiais. O PDF exige a entrega pela plataforma da FIAP em um documento `.txt` ou `.doc` que contenha o link de um Drive com acesso público, com os materiais da seção "Entrega" e os links da publicação AWS.
- **Critérios de aceitação:**
  - [ ] Existe uma pasta de Drive com exatamente os três materiais: vídeo do pitch, vídeo do MVP funcionando e relatório do projeto.
  - [ ] Cada vídeo tem duração de no máximo 8 minutos, conferida no arquivo final antes do envio.
  - [ ] A pasta e cada arquivo estão com acesso por link para qualquer pessoa, apenas leitura.
  - [ ] Existe um documento `.txt` (ou `.doc`) com o link público da pasta, o nome do projeto, os nomes da equipe e a lista dos materiais.
  - [ ] A verificação de acesso foi feita em janela anônima ou conta externa à equipe, abrindo o link do documento, a pasta, cada vídeo (reprodução) e o relatório.
  - [ ] O link do repositório de código citado no relatório abre sem autenticação, ou a restrição é declarada no documento.
  - [ ] O documento foi enviado pela plataforma da FIAP e a data da verificação foi registrada.
  - [ ] Nenhum token, e-mail real ou dado pessoal real aparece nos vídeos, no relatório ou no documento.

### ÉPICO 7 — Persistência e AWS (P2)

Este épico começa depois da demonstração local (TASK-014). TASK-007 e TASK-013 são entregas obrigatórias do caminho AWS da fase; SNS e SES permanecem extensões condicionais que não bloqueiam o deploy principal.

#### TASK-007 — Implementar o adapter DynamoDB

- **Prioridade:** P2
- **Dependências:** TASK-006, TASK-008 e TASK-014; deve ser concluída antes de TASK-013
- **Descrição:** implementar o adapter DynamoDB como persistência AWS do caminho de demonstração, seguindo a seção 7.5: projeção física das janelas, `Query` em chave conhecida, limite de referências lidas e filtragem explícita da janela. A API local (TASK-008) passa a poder usá-lo por configuração, sem mudar o domínio; a implementação é obrigatória para o deploy AWS da fase.
- **Critérios de aceitação:**
  - [ ] A modelagem física de vagas, interesses, ofertas, projeções e índices está documentada e corresponde à tabela de padrões de acesso da seção 7.5, sem criar nova entidade de domínio.
  - [ ] `WaitingInterest` permanece o registro canônico; a escrita gera uma referência por data UTC intersectada, na partição `AVAIL#{unitId}#{serviceCode}#{data}`, com chave de ordenação `{enteredAt}#{interestId}`, com `enteredAt` no formato de largura fixa da seção 7.1, e a avaliação da métrica no DynamoDB reproduz `countedAsRecovered` conforme a seção 9.4.
  - [ ] A declaração respeita no máximo 5 janelas de até 7 dias e grava no máximo 42 itens em uma única transação, junto com o item de bloqueio de duplicidade.
  - [ ] Retirada e aceite removem, na mesma transação, o bloqueio e as referências derivadas; recusa e expiração não alteram as referências; uma referência nunca é usada sem consultar o interesse canônico.
  - [ ] Candidatos são consultados por `Query` na partição da data UTC do horário da vaga, em ordem crescente, com `Limit = 100`; o caminho principal não usa `Scan`.
  - [ ] O limite de 100 conta referências projetadas lidas por tentativa, antes da filtragem de status, de paciente já tentado e de contenção do intervalo; ao atingi-lo sem candidato e com mais itens, a API retorna `422 CANDIDATE_LIMIT_REACHED`, igual ao fake.
  - [ ] A contenção `start <= scheduledAt < end` é verificada no adapter a partir do canônico, mesmo quando a referência foi criada para a data correta.
  - [ ] Criação de oferta, aceite, recusa e materialização da expiração usam transação ou atualização condicional.
  - [ ] Falha da condição de aceite não deixa alterações parciais e retorna o conflito definido.
  - [ ] A métrica lê todas as vagas do período pelo índice da unidade para os totais e pagina somente `evidencias`.
  - [ ] Mapeamentos domínio/DynamoDB, criação e remoção da projeção, e a mesma suíte de comportamento do fake têm testes.

#### TASK-013 — Preparar infraestrutura e deploy AWS obrigatório

- **Prioridade:** P1
- **Dependências:** TASK-003, TASK-007, TASK-010, TASK-011 e TASK-014; não depende de aprovação prévia para ser executada
- **Descrição:** preparar a infraestrutura AWS obrigatória do único `vaga-service` para o ambiente de demonstração. A tarefa cobre SAM/CloudFormation, Lambda Quarkus, API Gateway, DynamoDB, CloudWatch, IAM de menor privilégio, configuração por ambiente, deploy, outputs, smoke tests, rollback ou remoção segura e documentação. SNS e SES podem permanecer como adapters condicionais e não bloqueiam o deploy principal.
- **Critérios de aceitação:**
  - [ ] O template SAM/CloudFormation define o `vaga-service` em Lambda Quarkus, API Gateway, DynamoDB e os recursos de CloudWatch necessários ao fluxo.
  - [ ] A configuração separa os ambientes local, teste e demonstração, usa parâmetros, variáveis ou secrets externos e não inclui credenciais, tokens ou e-mails reais no código ou no template.
  - [ ] As roles e policies de IAM seguem menor privilégio para Lambda, DynamoDB, CloudWatch e o mecanismo de publicação usado; o adapter de notificação não recebe acesso ao DynamoDB sem necessidade.
  - [ ] O template passa em `sam validate --lint` e o empacotamento da Lambda Quarkus é reproduzível com `sam build`.
  - [ ] O deploy é executado em um ambiente AWS dedicado de demonstração, com nome de stack, região, parâmetros, outputs e procedimento documentados.
  - [ ] API Gateway encaminha as rotas da API para a Lambda Quarkus, e DynamoDB mantém a tabela dedicada da demonstração conforme a seção 7.5.
  - [ ] CloudWatch recebe logs operacionais sem tokens, segredos, e-mails completos ou dados clínicos, com retenção e identificação do ambiente documentadas.
  - [ ] O roteiro de TASK-014 é executado contra a API Gateway como smoke test, cobrindo criação de vaga, oferta, aceite ou recusa, reoferta e métrica.
  - [ ] Existe procedimento testado para rollback ou remoção segura da stack e da tabela dedicada, sem apagar recursos fora do ambiente de demonstração.
  - [ ] Não são adicionados EventBridge, SQS, RabbitMQ, GraphQL, scheduler recorrente ou módulos separados `receive-feedback`, `send-notification`, `generate-report` ou `local-http`.
  - [ ] SNS e SES permanecem opcionais: só são habilitados se o canal real for aprovado e não impedem o deploy principal com o adapter demonstrativo.
  - [ ] A documentação registra arquitetura, parâmetros, pré-requisitos, deploy, outputs, smoke tests, rollback/remoção, limites e evidências do ambiente de demonstração.

#### TASK-020 — Executar CD, publicação e verificação do deploy

- **Prioridade:** P1
- **Dependências:** TASK-013 e TASK-019; depende também de TASK-014 para o roteiro de smoke test
- **Descrição:** configurar a publicação após merge em `develop`, empacotar o único `vaga-service`, executar `sam build` e deploy AWS, registrar outputs, verificar a API Gateway com smoke tests, guardar evidências e documentar rollback ou remoção segura. A pipeline usa secrets/environments e OIDC, sem credenciais estáticas no repositório.
- **Critérios de aceitação:**
  - [ ] A pipeline de CD é disparada após merge em `develop` ou por uma execução manual controlada no mesmo branch, sem publicar alterações de outras branches.
  - [ ] A pipeline executa build Maven, testes aplicáveis, `sam build` e o deploy da stack de demonstração com os parâmetros do ambiente.
  - [ ] A autenticação AWS usa OIDC com GitHub Environment ou mecanismo equivalente de curta duração; não há access keys ou secrets AWS estáticos versionados.
  - [ ] Os outputs do CloudFormation, incluindo a URL base da API Gateway e o identificador da stack, são registrados como artefato e na documentação da publicação sem expor secrets.
  - [ ] Smoke tests contra a API Gateway verificam autenticação, criação de vaga, oferta, aceite ou recusa, reoferta e métrica conforme o roteiro aprovado.
  - [ ] A pipeline falha quando o empacotamento, deploy ou smoke test falhar e conserva logs e evidências suficientes para diagnóstico.
  - [ ] Existe procedimento documentado e verificado para rollback ou remoção segura da stack e da tabela de demonstração, limitado aos recursos do ambiente.
  - [ ] A publicação usa o único `vaga-service` e não cria `receive-feedback`, `send-notification`, `generate-report` ou `local-http` como módulos separados.
  - [ ] A documentação registra gatilho, parâmetros, outputs, smoke tests, evidências, rollback/remoção e os limites do ambiente de demonstração.

---

## 13. Dependências e ordem de entrega

| Ordem | Entrega | Tarefas | Depende de |
|---|---|---|---|
| 1 | Problema, escopo, personas, decisões e contratos HTTP | TASK-001, TASK-002 | nenhuma |
| 2 | Parent Maven, módulo, portas e principal interno | TASK-003, TASK-004 | contratos |
| 3 | Entidades, compatibilidade, ordem de espera, oferta, expiração e reoferta com fakes em memória | TASK-005, TASK-006 | portas e contratos |
| 4 | API HTTP local sobre os adapters em memória e autorização da demonstração | TASK-008, TASK-009 | domínio aprovado; tokens externos configurados |
| 5 | Fixtures, seed por roteiro e reset por reinício | TASK-017 | API local e autorização |
| 6 | Evento, notificação, retry e idempotência (publisher e consumidor locais) | TASK-010, TASK-011, TASK-012 | API local e autorização |
| 7 | Demonstração local ponta a ponta e testes | TASK-014, TASK-015 | itens 1 a 6 |
| 8 | Adapter DynamoDB obrigatório após a demonstração local | TASK-007 | TASK-014 e TASK-015 |
| 9 | Infraestrutura AWS obrigatória para o ambiente de demonstração | TASK-013 | TASK-007, TASK-010, TASK-011 e TASK-014 |
| 10 | CI, Sonar, JaCoCo e Quality Gate obrigatório | TASK-019 | TASK-003, TASK-015 |
| 11 | CD, publicação AWS e smoke tests contra API Gateway | TASK-020 | TASK-013, TASK-019 e TASK-014 |
| 12 | Relatório, roteiros, vídeos e pacote de entrega | TASK-016, TASK-018 | TASK-014, TASK-019 e TASK-020 |

A primeira entrega implementável é TASK-005 e TASK-006 com repositórios em memória. A demonstração local continua anterior à persistência e ao deploy AWS, mas TASK-007, TASK-013, TASK-019 e TASK-020 são entregas obrigatórias da fase. SNS e SES podem permanecer condicionais e não bloqueiam o deploy principal.

---

## 14. Riscos e contenções

| Risco | Contenção compatível com o MVP |
|---|---|
| O produto virar um agendador genérico | aceitar somente vagas já liberadas e não criar CRUD de consultas ou agenda completa |
| A compatibilidade virar uma caixa-preta | comparar somente unidade, serviço e janela; registrar `selectionCriteria` na oferta e devolvê-lo no `offer-next` |
| A ordem de espera ser confundida com prioridade clínica | usar apenas `enteredAt` entre compatíveis e documentar que não há decisão médica |
| A mesma pessoa receber nova tentativa na mesma vaga | excluir `interestId` e `patientId` que apareçam em qualquer oferta anterior daquele `slotId` |
| Dois pacientes aceitarem a mesma vaga | atualização condicional ou transação e teste de concorrência |
| A fronteira de expiração variar entre ambientes | usar `Instant` UTC, `Clock` injetável e regra `now >= expiresAt` para expiração |
| Uma oferta vencida bloquear a reoferta | `offer-next` materializa a expiração antes de verificar oferta pendente, com teste de chamada direta após o prazo |
| Paciente ficar preso a uma oferta que não quer | retirada é rejeitada com `409 INTEREST_IN_OFFER` e o caminho é a recusa; o prazo libera o interesse de qualquer forma |
| Oferta persistida ficar sem notificação | duas tentativas síncronas por estágio, `RETRY_REQUIRED`, `notification-retry` e log operacional |
| Envio duplicado de e-mail após falha no meio | limitação declarada (entrega ao menos uma vez); `eventId` em memória no adapter demonstrativo; sem prometer exatamente uma vez |
| A consulta DynamoDB ficar ampla demais ou exigir `Scan` | projeção por data na partição de unidade e serviço, `Query` com `Limit = 100` sobre referências, erro explícito `CANDIDATE_LIMIT_REACHED` |
| Escritas grandes na declaração de disponibilidade | no máximo 5 janelas de 7 dias e 42 itens por transação |
| O escopo AWS crescer | provar primeiro com um serviço Quarkus e adapters em memória; manter TASK-007, TASK-013 e TASK-020 limitadas ao caminho de deploy obrigatório, sem criar serviços ou módulos adicionais |
| SES impedir a demonstração | usar adapter demonstrativo, preservando o contrato de notificação |
| Autenticação consumir o MVP | usar bearer tokens externos na demonstração e manter principal interno independente do provedor |
| Demonstração não repetível ou com dados reais | fixtures fictícias, roteiro de preparação e reset por reinício (TASK-017) |
| Entrega inválida (link privado, vídeo acima de 8 min) | TASK-018 com verificação em janela anônima e conferência de duração |
| Exposição de dados pessoais | usar identificadores operacionais, e-mail estritamente necessário, mascarado nas respostas e ausente dos logs |
| Métrica sugerir impacto real sem base | apresentar apenas dados fictícios, período UTC explícito e limitações no relatório |

---

## 15. Critérios de avaliação do PDF

O PDF define os pesos: Problema e Impacto 20%, Inovação 20%, Funcionalidade do MVP 30%, Apresentação 20% e Documentação 10%.

### Problema e impacto — 20%

O backlog identifica a perda operacional de vagas liberadas e define `vagasLiberadas`, `vagasRecuperadas` e `taxaDeRecuperacao` para um período reproduzível. A apresentação deve mostrar um cenário fictício antes/depois e explicar o benefício para paciente e unidade sem inventar dados nacionais. Tarefas: TASK-001, TASK-016.

### Inovação — 20%

O diferencial está na combinação de disponibilidade declarada, compatibilidade operacional explicável, comando explícito, oferta com prazo, reoferta sem repetição e métrica de resultado. O recorte é menor que uma plataforma geral e evita decisões clínicas automatizadas. Tarefas: TASK-002, TASK-006.

### Funcionalidade do MVP — 30%

TASK-005, TASK-006, TASK-008, TASK-009, TASK-017, TASK-010, TASK-011, TASK-012 e TASK-014 formam a prova funcional local: registrar vaga, declarar disponibilidade, iniciar oferta, encontrar compatível, notificar, aceitar ou recusar, reofertar sem repetir e medir recuperação. TASK-015 sustenta a confiança nos testes. TASK-007, TASK-013, TASK-019 e TASK-020 completam a persistência AWS, o deploy, a qualidade e a publicação obrigatórios da fase. A demonstração local antecede o ambiente AWS, e nenhum dos dois depende de frontend.

### Apresentação — 20%

TASK-016 prepara dois vídeos de no máximo oito minutos: um pitch com equipe, problema, solução, diferencial, impacto e próximos passos; e uma demonstração que apresenta a API local e as evidências do deploy AWS, com a limitação do adapter de notificação e das integrações SNS/SES explicada quando aplicável. TASK-018 garante que os vídeos cheguem ao avaliador por link público.

### Documentação — 10%

TASK-001, TASK-002, TASK-016 e TASK-018 sustentam o relatório com resumo executivo, problema, solução, processo, detalhes técnicos, links úteis, aprendizados e próximos passos, mais o documento `.txt` ou `.doc` com o link do Drive. O material deve distinguir o que foi demonstrado do que é evolução futura.

---

## 16. Definição de pronto

### Para uma tarefa

Uma tarefa está pronta quando:

- [ ] Todos os critérios de aceitação da tarefa foram verificados.
- [ ] Testes relevantes cobrem sucesso, falha, prazo e autorização quando aplicável.
- [ ] Contratos, estados, timestamps e decisões alterados estão documentados.
- [ ] A separação entre domínio, aplicação e infraestrutura foi preservada.
- [ ] Nenhum segredo, token, dado clínico ou e-mail real foi incluído em código, logs ou documentação de exemplo.
- [ ] A tarefa respeita o não escopo e suas dependências.
- [ ] A limitação conhecida e o adapter demonstrativo, quando usados, estão identificados.
- [ ] Quando existir repositório Git, o trabalho está em commit com mensagem convencional que registra as verificações executadas (seção 17).

### Para o MVP

O MVP está pronto quando:

- [ ] O fluxo de vaga liberada, disponibilidade, comando de oferta, compatibilidade, notificação e aceite é demonstrável por API local.
- [ ] O critério de ordem de espera entre compatíveis aparece de forma explicável.
- [ ] Prazo, recusa, expiração na fronteira, reoferta direta após o prazo, reoferta sem repetição, retirada durante oferta, idempotência e concorrência têm comportamento testado.
- [ ] A métrica usa período UTC, calcula os totais sobre todo o período, mostra a vaga como recuperada somente após aceite válido e pagina apenas as evidências.
- [ ] Paciente e operador têm acesso limitado aos próprios dados e à própria unidade.
- [ ] Todos os endpoints respondem com os códigos, corpos e envelope de erro da seção 9.
- [ ] O domínio e a API local funcionam sem AWS; a arquitetura serverless posterior está documentada sem ser pré-requisito da prova.
- [ ] A demonstração é repetível por fixtures e reset documentados (TASK-017).
- [ ] A consulta física do DynamoDB está implementada para o caminho AWS, não usa `Scan` no caminho principal e informa o limite de referências.
- [ ] A publicação de evento e a notificação têm retry, status separados e reprocessamento manual verificáveis.
- [ ] O sistema não faz triagem, diagnóstico, priorização clínica, prontuário ou integração nacional.
- [ ] O relatório e os dois roteiros atendem aos requisitos do PDF, com vídeos limitados a oito minutos.
- [ ] O documento `.txt` ou `.doc` com o link público do Drive foi criado, verificado em acesso anônimo e enviado pela plataforma da FIAP (TASK-018).
- [ ] As decisões pendentes foram resolvidas ou aparecem como limitações explícitas da demonstração.

---

## 17. Registro de evidência e controle de versão

- **Estado atual:** a pasta `fase-5` é um repositório Git público (`jeffesa/9ADJT-fase-5`) na branch de trabalho e publicação `develop`, com o GitHub Project `9ADJT-fase-5` privado. O diff e as mensagens de commit servem de evidência das alterações; as fases 1 a 4 são somente referência de análise e não são alteradas.
- **Fora do alcance desta etapa de planejamento:** código, `pom.xml`, workflow, configuração Sonar, infraestrutura AWS, secrets e deploy não são criados agora. Eles permanecem entregas futuras obrigatórias do backlog, com SNS e SES condicionais.
- **Quando existir repositório:** cada tarefa gera commit com mensagem convencional (`feat:`, `fix:`, `docs:`, `chore:`, `refactor:`) que registra as verificações executadas, e a auditoria passa a comparar o diff com o escopo da tarefa.
- **Fases anteriores:** as fases 1 a 4 servem somente como referência de análise e não são alteradas.

---

## 18. Próximos passos após aprovação do backlog

1. Confirmar as decisões pendentes da seção 6.2 sem ampliar o recorte funcional; SNS e SES continuam condicionais e não bloqueiam o deploy.
2. Manter as tarefas deste backlog como issues no GitHub Project `9ADJT-fase-5`, com labels, milestones, prioridades e campos Kanban atualizados.
3. Implementar primeiro a fundação Java 17, Quarkus 3.8.4, o único `vaga-service` e o runner, conforme TASK-003.
4. Implementar o domínio com fakes em memória e validar TASK-005 e TASK-006.
5. Implementar a API local, a autorização, as fixtures, o evento e a notificação conforme os contratos aprovados (TASK-008, TASK-009, TASK-017, TASK-010 a TASK-012).
6. Executar a demonstração local e os testes (TASK-014, TASK-015), implementar o adapter DynamoDB (TASK-007), publicar a infraestrutura AWS (TASK-013), executar CI/Sonar/Quality Gate (TASK-019) e concluir CD, smoke tests e evidências (TASK-020).
7. Preparar relatório, vídeos e pacote de entrega (TASK-016, TASK-018), registrando o deploy AWS e mantendo SNS/SES como extensões condicionais.
