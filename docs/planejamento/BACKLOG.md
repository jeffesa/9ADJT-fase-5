# BACKLOG — Vaga Certa SUS | Fase 5

> Backlog executável do MVP backend-first do Hackaton-9ADJT. Este arquivo é a fonte de verdade para a implementação futura e para a sincronização das issues e do GitHub Project 16.
>
> **Limite desta fase:** somente planejamento e sincronização documental. Não criar agora código, `pom.xml`, Java, `run.sh`, workflow, template SAM, infraestrutura, segredo ou deploy. A execução futura será um único serviço `vaga-service`, Java 17, Quarkus 3.8.4, com deploy AWS demonstrável.
>
> **Repositório e projeto:** `jeffesa/9ADJT-fase-5` permanece público, o Project 16 permanece privado e `develop` é a branch de publicação. Dependências são texto deliberado, sem links rígidos entre issues.

## 1. Direção do produto

### Problema e hipótese

O Vaga Certa SUS recupera uma vaga de atendimento já liberada por cancelamento, reagendamento ou ausência esperada. O operador registra a vaga, e pacientes que declararam previamente quando conseguem comparecer podem receber uma oferta específica. O sistema cruza somente unidade, serviço e horário; não cria agenda genérica e não decide prioridade clínica.

A hipótese é que o registro de uma vaga realmente liberada, cruzado com disponibilidades declaradas, recupere parte dos horários que seriam perdidos e reduza contato manual. A demonstração usa dados fictícios. O impacto será medido por vagas recuperadas, sem afirmar resultado populacional não validado.

### Atores e primeiro fluxo

- **Paciente:** declara e retira disponibilidade, consulta as próprias ofertas e aceita ou recusa uma oferta dentro do prazo.
- **Operador da unidade:** registra a vaga liberada, chama `offer-next` para a própria unidade, acompanha o resultado, reprocessa notificação pendente e consulta a métrica autorizada.
- **Sistema:** seleciona o primeiro interesse compatível por `enteredAt`, cria oferta com validade, publica o evento e registra o resultado.

O fluxo executável é: registrar vaga; declarar disponibilidade; operador chamar `POST /v1/slots/{slotId}/offer-next`; selecionar o primeiro compatível por `enteredAt` e `interestId`; criar oferta com `expiresAt`; publicar `OFFER_CREATED`; notificar; aceitar, recusar ou expirar; reofertar sem repetir paciente/interesse; reprocessar notificação pendente somente por `POST /v1/offers/{offerId}/notifications/retry`; registrar `recoveredAt` após aceite válido. Esses paths são o contrato canônico usado na OpenAPI, nos testes HTTP e nos smoke tests.

### Escopo e não escopo

Inclui uma API backend-first, um serviço `vaga-service`, uma a cinco janelas de disponibilidade, compatibilidade explicável por unidade/serviço/intervalo, oferta expirável, recusa, expiração, reoferta controlada, evento `OFFER_CREATED`, adapter demonstrativo de e-mail, métrica de vagas recuperadas, bearer token de demonstração, dados fictícios, Java 17/Quarkus, DynamoDB, Lambda, API Gateway, CloudWatch, IAM, CI/CD, Sonar/JaCoCo/Quality Gate, SAM, smoke tests, rollback, `run.sh` e documentação operacional.

Ficam fora: frontend e aplicativo; triagem, diagnóstico, urgência, recomendação médica ou prioridade clínica; prontuário, sintomas, CPF, cartão SUS e dados clínicos; geolocalização, rotas e transporte; machine learning, pontuação opaca e otimização complexa; integração nacional, regulação ou agenda oficial; múltiplos canais; catálogo nacional; CRUD de consultas; scheduler recorrente; EventBridge, SQS, RabbitMQ, GraphQL, broker adicional ou múltiplas bases. Os módulos `receive-feedback`, `send-notification`, `generate-report` e `local-http` da fase 4 não serão copiados. SNS e SES são adapters condicionais e nunca pré-requisitos do núcleo, do build ou do deploy principal.

### Invariantes funcionais

- `patientId`, `actorId` e `unitId` do operador vêm do principal autenticado, nunca do corpo.
- Timestamps são `Instant` UTC e usam `Clock` injetável. Aceite só vale quando `now < expiresAt`; `now == expiresAt` materializa `EXPIRED`.
- `LiberatedSlot`: `AVAILABLE → OFFERED → RECOVERED`, ou `OFFERED → AVAILABLE` em recusa/expiração.
- `WaitingInterest`: `WAITING → OFFERED → FULFILLED`, ou retorno a `WAITING`; retirada durante oferta responde `409 INTEREST_IN_OFFER`.
- `SlotOffer`: `PENDING → ACCEPTED`, `DECLINED` ou `EXPIRED`; oferta encerrada nunca é reaberta.
- O candidato é o primeiro compatível em `enteredAt`, com desempate por `interestId`; uma tentativa não repete paciente nem interesse para a mesma vaga.
- Evento e notificação têm estados separados, idempotência por `eventId` e entrega ao menos uma vez explicitamente documentada.
- A métrica deriva `vagasLiberadas`, `vagasRecuperadas` e taxa nula sem denominador, com paginação de evidências.

## 2. Arquitetura futura

A implementação terá um único módulo de negócio `vaga-service`, Java 17, Maven e Quarkus 3.8.4, em Clean Architecture (`infra → application → domain`). O domínio não terá anotações de framework. O caminho AWS é API Gateway → Lambda Quarkus → DynamoDB, com CloudWatch e IAM de menor privilégio. A referência concreta de desenvolvimento é a fase 4, adaptada ao único serviço: POM pai/filho, profiles, compilação, menu `run.sh`, testes, JaCoCo/Sonar Quality Gate, CI, SAM, OIDC, logs, métricas, alarmes, smoke, rollback, remoção protegida e documentação.

Árvore futura mínima:

```text
pom.xml
vaga-service/pom.xml
vaga-service/src/main/java/com/fiap/vagacerta/{domain,application,infra}
vaga-service/src/test/java/com/fiap/vagacerta/{domain,application,infra}
vaga-service/src/main/resources/application.properties
infra/template.yaml
infra/samconfig.toml
.github/workflows/ci-cd.yml
run.sh
scripts/smoke-test.sh
docs/README.md
docs/API.md
docs/SECURITY.md
docs/contracts/openapi.yaml
docs/contracts/events.md
docs/deploy/AWS_DEPLOY_GUIDE.md
docs/qualidade/MONITORING_GUIDE.md
docs/operation/
```

## 3. Inventário executável

Cada task contém título técnico, objetivo, contexto, artefatos com caminhos concretos, componentes/módulos, comandos de desenvolvimento/verificação, aceitação objetiva, dependências em texto, Definition of Done e o que desbloqueia.

### TASK-001 — Maven/Quarkus/Java 17 foundation

- **Objetivo:** criar a base compilável de um único serviço Quarkus para que qualquer desenvolvedor consiga iniciar o projeto com Java 17.
- **Contexto:** a primeira entrega deve seguir a fundação da fase 4, com POM pai, módulos explícitos, BOM e compilação real, sem começar por documentação de produto.
- **Artefatos:** `pom.xml` raiz com `<modules><module>vaga-service</module></modules>`, `vaga-service/pom.xml`, `vaga-service/src/main/resources/application.properties`, `application-dev.properties`, `application-test.properties`, `application-prod.properties`, `vaga-service/src/test/java/com/fiap/vagacerta/configuration/ProfileConfigurationTest.java` e `.gitignore` com `target/`, `.idea/`, `.DS_Store`, `.env` e `.aws/`.
- **Componentes/módulos:** parent Maven; único módulo `vaga-service`; Quarkus BOM 3.8.4; Java 17; extensões REST JSON, OpenAPI, Bean Validation, Lambda e DynamoDB; profiles executáveis `dev`, `test` e `prod`. `dev` fixa `vaga.persistence.adapter=localstack`, `quarkus.dynamodb.endpoint-override=http://localhost:4566` e `quarkus.aws.region=us-east-1`; `test` fixa `vaga.persistence.adapter=mock` e não define endpoint AWS; `prod` fixa `vaga.persistence.adapter=dynamodb`, exige `AWS_REGION` e não define endpoint override. SNS/SES não entram como dependência obrigatória.
- **Comandos/verificação:** `java -version`; `mvn -B clean compile`; `mvn -B -Pdev help:active-profiles`; `mvn -B -Ptest clean compile`; `AWS_REGION=us-east-1 mvn -B -Pprod -Dquarkus.profile=prod -Dtest=ProfileConfigurationTest test`; `bash -o pipefail -c 'set +e; output=$(env -u AWS_REGION -u QUARKUS_AWS_REGION mvn -B -Pprod -Dquarkus.profile=prod -Dtest=ProfileConfigurationTest test 2>&1); code=$?; test $code -ne 0; printf "%s" "$output" | grep -Eq "AWS_REGION|region"'`; conferir os três arquivos de profile com `grep` para os valores `localstack`/`http://localhost:4566`, `mock` e `dynamodb`/`AWS_REGION`, além de confirmar o único módulo e os arquivos secretos ignorados. O teste de profile deve iniciar a configuração Quarkus, não apenas compilar propriedades.
- **Critérios de aceitação:** `mvn -B clean compile` termina com sucesso em JDK 17; os POMs gerenciam Quarkus 3.8.4 e Java 17; os três profiles existem e selecionam exatamente os adapters/endpoints descritos; `ProfileConfigurationTest` passa com `AWS_REGION=us-east-1` e a mesma execução com `AWS_REGION` e `QUARKUS_AWS_REGION` removidos falha durante a validação/bootstrap da configuração e menciona a região ausente; `prod` não aponta para localhost; a extensão Lambda e DynamoDB estão declaradas; nenhum módulo da fase 4 foi criado.
- **Dependências:** nenhuma; é a fundação técnica inicial.
- **Definition of Done:** POM pai/filho, profiles, extensões, `.gitignore` e compilação verde estão revisados em uma árvore limpa.
- **Desbloqueia:** TASK-002.

### TASK-002 — Clean Architecture package structure and profiles

- **Objetivo:** estabelecer a direção de dependências e a configuração executável do serviço antes das regras de negócio.
- **Contexto:** o domínio precisa permanecer independente de Quarkus e AWS, enquanto a composição deve permitir trocar fake por DynamoDB.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/domain/`, `application/`, `infra/`, `vaga-service/src/test/java/com/fiap/vagacerta/architecture/CleanArchitectureTest.java`, `vaga-service/src/main/resources/application.properties`, `application-dev.properties`, `application-test.properties` e `application-prod.properties`.
- **Componentes/módulos:** pacotes domain/application/infra; composition root; configuração de porta, tabela e logging por profile; teste ArchUnit em `CleanArchitectureTest.java` que verifica a direção de dependências e a seleção de adapter. `dev` aponta para LocalStack em `http://localhost:4566` com `vaga.persistence.adapter=localstack`; `test` usa `vaga.persistence.adapter=mock` sem endpoint AWS; `prod` usa `vaga.persistence.adapter=dynamodb`, exige `AWS_REGION` e rejeita endpoint local.
- **Comandos/verificação:** `mvn -B clean verify`; `mvn -B -Dtest=CleanArchitectureTest test`; `mvn -B -Pdev -Dquarkus.profile=dev test`; `mvn -B -Ptest -Dquarkus.profile=test test`; `mvn -B -Pprod -Dquarkus.profile=prod -DskipTests compile`; verificar que `domain` não importa Quarkus, AWS ou HTTP e que cada profile carrega o adapter esperado sem segredo.
- **Critérios de aceitação:** a regra `infra → application → domain` é verificada automaticamente; o domínio compila sem framework; `dev`, `test` e `prod` carregam propriedades distintas e seguras, com os endpoints/adapters fixados; o profile `prod` não usa localhost; nenhum adapter é usado pelo domínio.
- **Dependências:** TASK-001, porque os POMs e o módulo precisam existir.
- **Definition of Done:** árvore, composição, profiles e teste de direção passam em `mvn -B clean verify`.
- **Desbloqueia:** TASK-003.

### TASK-003 — Domain entities, states, values, and invariants

- **Objetivo:** implementar as entidades e invariantes que tornam a recuperação de vaga determinística e explicável.
- **Contexto:** toda regra de estado deve ser testável sem HTTP, AWS ou anotações de framework.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/domain/slot/`, `interest/`, `offer/`, `shared/` e testes em `vaga-service/src/test/java/com/fiap/vagacerta/domain/`.
- **Componentes/módulos:** `LiberatedSlot`, `WaitingInterest`, `SlotOffer`, value objects de unidade/serviço/janela, enums de estado, `Instant` UTC, `Clock` injetável e transições.
- **Comandos/verificação:** `mvn -B -pl vaga-service -Dtest='*DomainTest' test`; testar janelas `[start,end)`, `now < expiresAt`, igualdade na fronteira, quantidade de janelas, duração e todas as transições legais/ilegais.
- **Critérios de aceitação:** entidades rejeitam entrada inválida; oferta encerrada não reabre; `now == expiresAt` expira; o domínio não importa Quarkus/AWS; cada transição inválida gera erro testável.
- **Dependências:** TASK-002.
- **Definition of Done:** modelo, invariantes e testes unitários de fronteira passam sem infraestrutura externa.
- **Desbloqueia:** TASK-004.

### TASK-004 — Application ports and composition

- **Objetivo:** definir contratos de entrada e saída para executar os casos de uso sem acoplar regra a adapters.
- **Contexto:** persistência, eventos, notificação e autenticação terão implementações fake e AWS; a aplicação deve depender de interfaces estáveis.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/application/port/in/`, `port/out/`, `application/Principal.java`, composition root em `infra/config/` e testes de contrato.
- **Componentes/módulos:** input ports; gateways de slot/interesse/oferta/métrica; operação atômica; `Clock`; `EventPublisher`; `NotificationSender`; `AuthenticationPort`; principal autenticado sem token no domínio.
- **Comandos/verificação:** `mvn -B clean verify`; executar testes de contrato da aplicação sem AWS/HTTP; inspecionar imports e registrar as interfaces públicas.
- **Critérios de aceitação:** portas têm entradas, saídas e erros explícitos; `Principal` fornece `patientId`, `actorId` e `unitId` derivados; regras não aparecem em adapters; testes comprovam a direção de dependência.
- **Dependências:** TASK-003.
- **Definition of Done:** portas, principal, composição e testes de contrato compilam e passam sem credenciais.
- **Desbloqueia:** TASK-005.

### TASK-005 — Application use cases and matching orchestration

- **Objetivo:** implementar os casos de uso do fluxo completo sobre as portas definidas.
- **Contexto:** a aplicação coordena regras de negócio, relógio e operações atômicas, mas não conhece HTTP nem detalhes do DynamoDB.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/application/usecase/`, `application/service/` e testes em `vaga-service/src/test/java/com/fiap/vagacerta/application/`.
- **Componentes/módulos:** criar vaga; declarar disponibilidade; `offer-next`; aceitar, recusar e expirar oferta; reofertar; retirar interesse; métrica; ordem por `enteredAt`/`interestId`; limite 100; chamadas de evento e notificação.
- **Comandos/verificação:** `mvn -B -Dtest='*UseCaseTest' test`; usar `Clock` determinístico; verificar candidato compatível/incompatível, ordem, fronteira de expiração, aceite e reoferta sem repetição.
- **Critérios de aceitação:** cada caso de uso retorna resultado e erro explícitos; matching compara unidade/serviço/intervalo; uma vaga tem no máximo uma oferta pendente; a aplicação não importa AWS ou JAX-RS.
- **Dependências:** TASK-004.
- **Definition of Done:** casos de uso orquestram o primeiro fluxo e testes cobrem caminho feliz, rejeições e concorrência simulada.
- **Desbloqueia:** TASK-006.

### TASK-006 — Fake persistence and deterministic local MVP

- **Objetivo:** fornecer gateways em memória que executem o fluxo inteiro antes da persistência AWS.
- **Contexto:** o fake é a referência funcional para comparar o adapter DynamoDB sem alterar comportamento.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/infra/fake/`, `vaga-service/src/test/java/com/fiap/vagacerta/infra/fake/`, `docs/testing/FAKE_BEHAVIOR.md` e fixtures de teste.
- **Componentes/módulos:** repositórios fake de vagas, interesses e ofertas; operação atômica; cursor; paginação; controle de duplicidade; armazenamento de eventos e notificações; `FAKE_BEHAVIOR.md` lista as diferenças permitidas entre fake e DynamoDB por cenário.
- **Comandos/verificação:** `mvn -B clean verify`; executar o fluxo local com `Clock` fixo; testar concorrência, no-op idempotente, paginação, limite de 100 candidatos e reinício do processo; conferir `docs/testing/FAKE_BEHAVIOR.md` contra os cenários automatizados.
- **Critérios de aceitação:** criar/retirar/aceitar não deixa estados impossíveis; duas chamadas concorrentes não recuperam a mesma vaga; o fake suporta todo o fluxo da seção 1 sem AWS; paginação não perde nem duplica item.
- **Dependências:** TASK-005.
- **Definition of Done:** fakes, testes determinísticos e `docs/testing/FAKE_BEHAVIOR.md` reproduzem o MVP local e registram, por cenário, as diferenças permitidas para DynamoDB.
- **Desbloqueia:** TASK-007.

### TASK-007 — REST API, OpenAPI, validation, and error envelopes

- **Objetivo:** expor o fluxo em uma API REST versionada, validada e verificável por contrato.
- **Contexto:** handlers devem traduzir HTTP para input ports, sem conter matching, transação ou regra de estado. Esta task valida o contrato HTTP e os erros de domínio disponíveis antes da autenticação; a matriz `401/403` pertence à TASK-008 e às verificações de segurança posteriores.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/infra/http/`, DTOs/mappers/resources, `vaga-service/src/main/resources/META-INF/openapi.yaml`, `docs/API.md` e testes HTTP de contrato sem autenticação.
- **Componentes/módulos:** endpoints com contratos finitos: `POST /v1/slots` (201, corpo `slotId`/janela); `POST /v1/interests` (201, corpo `interestId`); `DELETE /v1/interests/{interestId}` (204); `POST /v1/slots/{slotId}/offer-next` (201 com `offerId`/`expiresAt`, ou 204 sem candidato); `POST /v1/offers/{offerId}/accept` (200 com `recoveredAt`); `POST /v1/offers/{offerId}/decline` (200 com estado `DECLINED`); `POST /v1/offers/{offerId}/expire` (200 com estado `EXPIRED`); `POST /v1/slots/{slotId}/reoffer` (201 com novo `offerId`); `POST /v1/offers/{offerId}/notifications/retry` (202 com `eventId`/estado); `GET /v1/offers` (200 com cursor); `GET /v1/metrics/recovered-slots` (200 com `vagasLiberadas`, `vagasRecuperadas`, `taxa` e evidências paginadas); OpenAPI; Bean Validation; `X-Request-Id`; envelope RFC 7807-style.
- **Comandos/verificação:** `mvn -B -Dtest='*HttpTest' test`; validar o OpenAPI; executar exemplos `curl` para cada rota, payload, resposta de sucesso e status `400`, `404` e `409` previstos; deixar `401/403` para a matriz da TASK-008.
- **Critérios de aceitação:** toda rota documenta request, resposta e status; entrada inválida responde `400`; recurso ausente `404`; conflito responde `409`; erro contém `type`, `title`, `status`, `detail`, `instance` e request ID; não há lógica de matching no resource; nenhum teste desta task exige bearer ou afirma cobertura de autorização.
- **Dependências:** TASK-006.
- **Definition of Done:** API local sobre fake, especificação OpenAPI, DTOs e testes HTTP verdes.
- **Desbloqueia:** TASK-008.

### TASK-008 — Bearer authentication and actor authorization

- **Objetivo:** impedir que um cliente falsifique identidade, paciente ou unidade e limitar cada operação ao ator autorizado.
- **Contexto:** o token é configuração de demonstração; identidade e escopo devem nascer do principal autenticado.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/infra/security/`, políticas em `application`, `docs/SECURITY.md` e testes de segurança.
- **Componentes/módulos:** bearer resolver; `Principal`; ownership de paciente; escopo de operador por unidade; mapeamento `401/403/404/409`; redaction.
- **Comandos/verificação:** `mvn -B -Dtest='*SecurityTest' test`; testar token ausente/inválido, paciente alheio, operador de outra unidade, recurso inexistente e conflito de oferta.
- **Critérios de aceitação:** `patientId`, `actorId` e `unitId` enviados no corpo são ignorados ou rejeitados; a matriz de status é consistente; token, e-mail completo e dado clínico não aparecem em resposta/log; segredos vêm de configuração não versionada.
- **Dependências:** TASK-007.
- **Definition of Done:** autenticação, autorização, redaction e matriz de erros estão implementados e testados.
- **Desbloqueia:** TASK-009.

### TASK-009 — Local fixtures, seed, and reset procedure

- **Objetivo:** tornar a demonstração local repetível com dados fictícios, sem criar endpoint de seed/reset.
- **Contexto:** desenvolvedores precisam reproduzir o primeiro fluxo e limpar o ambiente sem dados reais ou segredos no repositório.
- **Artefatos:** `docs/demo/fixtures.md`, `docs/api-collection/local-scenario.json`, `scripts/local-scenario.sh`, `docs/demo/reset.md` e `docs/demo/application-test.properties.example`.
- **Componentes/módulos:** fixtures `example.org`; roteiro de criar vaga/disponibilidade/oferta; expiração controlada; reinício do processo para reset; coleção JSON e script shell que executa a mesma sequência.
- **Comandos/verificação:** `bash scripts/local-scenario.sh`; executar o cenário duas vezes após reiniciar; verificar que não existe rota seed/reset e que `git grep` não encontra tokens reais.
- **Critérios de aceitação:** somente valores fictícios são usados; a repetição produz resultados determinísticos; reset é documentado como reinício/limpeza local, não como endpoint; nenhum segredo é versionado.
- **Dependências:** TASK-008.
- **Definition of Done:** fixtures, coleção, script e reset reproduzível estão prontos para uso local.
- **Desbloqueia:** TASK-010.

### TASK-010 — OFFER_CREATED event contract and publication

- **Objetivo:** publicar um evento estável depois de persistir a oferta, com payload seguro e identificador idempotente.
- **Contexto:** consumidores podem receber a mesma mensagem mais de uma vez; o estado do evento não pode ser confundido com o da notificação.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/application/event/`, `application/port/out/EventRecordStore.java`, `infra/messaging/`, `docs/contracts/events.md`, `docs/testing/FAILURE_INJECTION.md`, `vaga-service/src/main/resources/application-test.properties` e testes de serialização/publicação.
- **Componentes/módulos:** `OFFER_CREATED`; `eventId`; registro durável `EVENT#{eventId}` com `eventStatus` `PENDING|PUBLISHED|RETRY_REQUIRED|FAILED`, contador, `nextAttemptAt` e retenção terminal de 30 dias; publisher/consumer local; persistência antes da publicação; payload com offer/slot/patient reference mínimo; seam de falha determinística controlado por `vaga.test.failure-injection=off|event-before-publish|event-after-publish|notification-temporary|notification-permanent`, com `off` como padrão seguro e permitido somente no profile de teste. Falha transitória de publicação leva `PENDING → RETRY_REQUIRED`; depois do limite, `RETRY_REQUIRED → FAILED`; publicação bem-sucedida leva `PENDING|RETRY_REQUIRED → PUBLISHED`.
- **Comandos/verificação:** `mvn -B -Dtest='*EventTest' test`; executar os testes com `-Dvaga.test.failure-injection=event-before-publish` e `event-after-publish`; simular falha antes/depois da publicação, restaurar `-Dvaga.test.failure-injection=off`, reenviar o mesmo `eventId` e conferir ordem e schema; verificar em `docs/testing/FAILURE_INJECTION.md` que o seam não existe no profile prod.
- **Critérios de aceitação:** não há evento para oferta não persistida; payload não contém token, clínica ou e-mail completo; reentrega do mesmo `eventId` não cria segundo efeito; `eventStatus` e `notificationStatus` são campos separados e pertencem a registros distintos; falha transitória deixa o evento em `RETRY_REQUIRED`, falha permanente após o limite deixa-o em `FAILED`, e sucesso deixa-o em `PUBLISHED`; cada modo de falha produz o estado esperado nos testes e o valor padrão `off` não injeta falhas.
- **Dependências:** TASK-009.
- **Definition of Done:** contrato versionado, publisher local e testes de ordem/reentrega passam.
- **Desbloqueia:** TASK-011.

### TASK-011 — Conditional notification adapter

- **Objetivo:** enviar a notificação demonstrativa após publicação sem tornar SNS/SES requisito do núcleo.
- **Contexto:** a decisão funcional preserva um adapter demonstrativo e mantém SNS/SES condicionais, isolados e substituíveis.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/infra/notification/`, configuração condicional em `application-*.properties`, `docs/contracts/notifications.md` e testes.
- **Componentes/módulos:** `NotificationSender`; sender demonstrativo local; adapters opcionais SES/SNS; template seguro; classificação de falha.
- **Comandos/verificação:** `mvn -B clean verify`; executar sem credenciais AWS; testar que o sender inicia somente em `PUBLISHED`, não duplica por `eventId` e classifica falha temporária/permanente.
- **Critérios de aceitação:** build e deploy principal funcionam sem SES/SNS; mensagem contém somente dados necessários e fictícios; falha de notificação não desfaz oferta; adapters opcionais ficam claramente separados.
- **Dependências:** TASK-010.
- **Definition of Done:** sender demonstrativo e configuração condicional têm testes e documentação de limites.
- **Desbloqueia:** TASK-012.

### TASK-012 — Retry, idempotency, and delivery states

- **Objetivo:** tornar reprocessamento seguro quando eventos ou notificações falharem ou forem entregues repetidamente.
- **Contexto:** a entrega é ao menos uma vez e possui janela entre envio e gravação de `SENT`; estados separados permitem diagnóstico.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/application/retry/`, `application/port/out/NotificationRecordStore.java`, atualizações condicionais nos adapters, `docs/contracts/events.md` e `docs/operation/DELIVERY_STATES.md`.
- **Componentes/módulos:** estado de evento separado do estado de notificação e armazenado por seus próprios records; `EVENT#{eventId}` usa `eventStatus` `PENDING|PUBLISHED|RETRY_REQUIRED|FAILED`, enquanto `NOTIFY#{eventId}` usa `notificationStatus` `PENDING|SENT|RETRY_REQUIRED|FAILED`, ambos com contador, `nextAttemptAt` e retenção terminal de 30 dias; máximo de duas tentativas por estágio; idempotência por `eventId`; evento `PENDING → PUBLISHED`, ou `PENDING → RETRY_REQUIRED → PUBLISHED|FAILED`; notificação `PENDING → SENT`, ou `PENDING → RETRY_REQUIRED → SENT|FAILED`.
- **Comandos/verificação:** `mvn -B -Dtest='*RetryTest' test`; simular falha temporária/permanente, duplicidade, corrida, oferta encerrada e retry já concluído; confirmar que evento publicado não é republicado e que consumidor duplicado não envia duas notificações.
- **Critérios de aceitação:** estágio concluído nunca é repetido; oferta permanece válida quando notificação falha; tentativa excedente termina em estado terminal; a limitação entre envio e `SENT` está testada e descrita.
- **Dependências:** TASK-011.
- **Definition of Done:** matriz, limites, logs seguros e testes de concorrência/idempotência passam.
- **Desbloqueia:** TASK-013.

### TASK-013 — DynamoDB model, indexes, pagination, and transactions

- **Objetivo:** substituir o fake por DynamoDB sem mudar regras, contratos ou resultados do MVP.
- **Contexto:** a busca de candidatos precisa de projeção por disponibilidade, ordenação por `enteredAt` e proteção contra corridas.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/infra/persistence/dynamodb/`, mappers/records, `infra/template.yaml` (tabela futura), documentação em `docs/architecture/DYNAMODB.md` e testes de contrato.
- **Componentes/módulos:** tabela `VagaCertaTable` com chave primária `PK`/`SK` (String/String). Cada entidade canônica ocupa um item próprio, sem alternativas na mesma chave: slot `PK=SLOT#<slotId>`, interest `PK=INTEREST#<interestId>`, offer `PK=OFFER#<offerId>`, evento `PK=EVENT#<eventId>` e notificação `PK=NOTIFY#<eventId>`; todos usam `SK=META`. A projeção de disponibilidade usa itens distintos `PK=AVAIL#<unitId>#<serviceCode>#<yyyy-MM-dd>`, `SK=<enteredAt>#<interestId>#<windowId>`, e atributos `interestId`, `windowId`, `windowStart`, `windowEnd`, `enteredAt`, `GSI1PK=ENTITY#<type>`, `GSI1SK=STATE#<state>#<updatedAt>#<id>`; o índice exato é `EntityStateIndex` (`GSI1PK`/`GSI1SK`, projeção `INCLUDE` dos atributos `status`, `unitId`, `serviceCode`, `updatedAt`). Para cada uma das uma a cinco janelas, criar uma referência em cada data UTC coberta pelo intervalo semiaberto `[windowStart,windowEnd)`, apagar referências antigas e gravar as novas em operação condicional/transacional; usar `Query` na tabela e `EntityStateIndex` somente para estado. Registros `EVENT#{eventId}` e `NOTIFY#{eventId}` mantêm estados separados; o limite de 100 conta interesses distintos após deduplicar referências de várias datas, não itens físicos. Mappers e testes de contrato devem afirmar exatamente cada par PK/SK e rejeitar chave composta com dois tipos de entidade.
- **Comandos/verificação:** `mvn -B -Dtest='*Dynamo*Test' test`; validar mappers, criação/remoção da projeção de todas as janelas, condições/transações, estados de evento/notificação, paginação, corrida aceite/expiração e equivalência fake/Dynamo; confirmar que matching consulta somente as partições de data relevantes, deduplica por `interestId`, para em 100 candidatos distintos e não usa `Scan`.
- **Critérios de aceitação:** criação/retirada/aceite protegem unicidade e estado com condições/transações; a rota lê no máximo 100 referências por tentativa; cursor não perde item; índice e chave suportam a ordem; nenhuma tabela de outro serviço é criada.
- **Dependências:** TASK-012 e TASK-006; o fake continua referência de comportamento.
- **Definition of Done:** adapter, modelo, índices, paginação, transações e testes de corrida reproduzem o contrato.
- **Desbloqueia:** TASK-014.

### TASK-014 — Unit and application test suite

- **Objetivo:** consolidar a suíte automatizada das regras e casos de uso sem credenciais AWS.
- **Contexto:** testes de domínio, aplicação, fakes, eventos, autorização e métricas precisam falhar de forma determinística antes da integração real.
- **Artefatos:** `vaga-service/src/test/java/com/fiap/vagacerta/domain/`, `application/`, `infra/fake/`, fixtures e configuração de testes.
- **Componentes/módulos:** JUnit 5; mocks/fakes; `Clock` fixo; transições; matching; autorização; métricas; retry/idempotência; persistência em memória. Esta task não configura nem exige JaCoCo; os relatórios pertencem à TASK-018.
- **Comandos/verificação:** `mvn -B clean verify`; executar sem `AWS_ACCESS_KEY_ID`/credenciais; conferir a lista de testes; executar `test ! -e vaga-service/target/site/jacoco && find vaga-service/target/surefire-reports -type f -name '*.xml'` para confirmar que há relatórios JUnit, mas JaCoCo ainda não foi configurado.
- **Critérios de aceitação:** toda transição e caso de uso do primeiro fluxo tem teste; fronteira `now == expiresAt`, ordem e duplicidade são cobertas; testes não acessam AWS; nenhuma configuração de JaCoCo é antecipada nesta task.
- **Dependências:** TASK-013.
- **Definition of Done:** suíte verde, relatórios JUnit em `vaga-service/target/surefire-reports/` e todos os cenários listados têm teste automatizado; a geração de JaCoCo permanece pendente exclusivamente para a TASK-018.
- **Desbloqueia:** TASK-015.

### TASK-015 — DynamoDB-compatible persistence integration tests

- **Objetivo:** provar o comportamento do adapter DynamoDB em um ambiente local compatível antes da AWS.
- **Contexto:** testes unitários não comprovam `Query`, condições, transações e projeções físicas.
- **Artefatos:** `vaga-service/src/test/java/com/fiap/vagacerta/infra/persistence/integration/`, `vaga-service/pom.xml` com profile Maven `integration`, `docker-compose.test.yml`, `docs/testing/PERSISTENCE_TESTS.md` e `docs/evidence/persistence/README.md`.
- **Componentes/módulos:** DynamoDB Local em `docker-compose.test.yml` na porta `8000`; profile `integration` que ativa somente os testes de integração e configura `quarkus.dynamodb.endpoint-override=http://localhost:8000`; credenciais locais fixas `test` e região `us-east-1`, sem AWS real; criação de tabela e GSI; fixtures; limpeza por teste; comparação com fake.
- **Comandos/verificação:** `bash -o errexit -o nounset -o pipefail -c 'trap "docker compose -f docker-compose.test.yml down" EXIT; docker compose -f docker-compose.test.yml up -d; AWS_ENDPOINT_URL_DYNAMODB=http://localhost:8000 AWS_ACCESS_KEY_ID=test AWS_SECRET_ACCESS_KEY=test AWS_REGION=us-east-1 mvn -B -Pintegration -pl vaga-service verify'`; executar uma falha deliberada para confirmar que o `trap` encerra o compose e preserva o código de saída; conferir no profile e na documentação o endpoint, credenciais locais e ausência de AWS real.
- **Critérios de aceitação:** o profile `integration` existe em `vaga-service/pom.xml`, ativa somente os testes de integração e aponta para `http://localhost:8000`; testes verificam condição, `TransactWriteItems`, projeção, cursor, limite 100 e corrida; setup não usa AWS real; fake e adapter retornam os mesmos resultados nos cenários cobertos; o wrapper encerra o compose tanto em sucesso quanto em falha e preserva o código do Maven.
- **Dependências:** TASK-013 e TASK-014.
- **Definition of Done:** integração local automatizada, documentada e verde, com ambiente encerrado ao fim.
- **Desbloqueia:** TASK-016.

### TASK-016 — HTTP contract and security tests

- **Objetivo:** validar pela fronteira HTTP o contrato, a segurança e a serialização reais.
- **Contexto:** testes de aplicação não detectam erro de DTO, status, OpenAPI, cursor ou redaction.
- **Artefatos:** `vaga-service/src/test/java/com/fiap/vagacerta/infra/http/`, fixtures OpenAPI, `docs/testing/HTTP_CONTRACT_TESTS.md`.
- **Componentes/módulos:** Quarkus test client; request/response JSON; Bean Validation; principal derivado; envelopes; cursor/limite; expiração; autorização; contrato canônico de retry `POST /v1/offers/{offerId}/notifications/retry`, o mesmo usado na TASK-007, TASK-017 e TASK-024.
- **Comandos/verificação:** `mvn -B -Dtest='*ContractTest,*HttpSecurityTest' test`; validar OpenAPI contra as rotas; executar a matriz `401/403/404/409`.
- **Critérios de aceitação:** todos os endpoints têm sucesso e falhas verificadas; nenhum retorno inesperado é `501`; campos de identidade do corpo não alteram o principal; cursor, limite e redaction são testados; status e envelope coincidem com OpenAPI.
- **Dependências:** TASK-015.
- **Definition of Done:** contrato HTTP, segurança e serialização aprovados por testes automatizados.
- **Desbloqueia:** TASK-017.

### TASK-017 — Local end-to-end smoke flow

- **Objetivo:** comprovar duas execuções repetíveis do fluxo completo local antes da infraestrutura AWS.
- **Contexto:** o MVP backend-first precisa demonstrar recuperação explicável sem frontend e sem dados reais.
- **Artefatos:** `scripts/local-smoke-test.sh`, `docs/demo/LOCAL_SMOKE.md`, `docs/testing/FAILURE_INJECTION.md` e `docs/evidence/local-smoke/` contendo `run-1.json`, `run-2.json` e `summary.md`, todos sanitizados.
- **Componentes/módulos:** aplicação Quarkus local; fixture; curl; reinício; `POST /v1/slots`, `POST /v1/interests`, `POST /v1/slots/{slotId}/offer-next`, `POST /v1/offers/{offerId}/decline`, `POST /v1/offers/{offerId}/expire`, `POST /v1/slots/{slotId}/reoffer`, `POST /v1/offers/{offerId}/accept`, `POST /v1/offers/{offerId}/notifications/retry` e `GET /v1/metrics/recovered-slots`; execução controlada pelo seam `vaga.test.failure-injection=off|event-before-publish|event-after-publish|notification-temporary|notification-permanent`, sempre `off` por padrão e aceito somente em teste.
- **Comandos/verificação:** `./scripts/local-smoke-test.sh`; executar duas vezes com reinício entre execuções; executar também `VAGA_TEST_FAILURE_INJECTION=notification-temporary ./scripts/local-smoke-test.sh` e `VAGA_TEST_FAILURE_INJECTION=event-after-publish ./scripts/local-smoke-test.sh`, confirmando retry e reentrega determinísticos; verificar token ausente, ator proibido, status inesperado, ausência de `501` e que a configuração de falha não existe no profile prod.
- **Critérios de aceitação:** a oferta registra unidade/serviço/janela e candidato explicável; recusa/expiração permite reoferta sem repetição; aceite registra recuperação uma vez; retry é idempotente; métrica é consistente; script falha em status inesperado; os modos `notification-temporary` e `event-after-publish` produzem evidência de falha e recuperação sem alterar o comportamento quando o valor é `off`.
- **Dependências:** TASK-016.
- **Definition of Done:** smoke local reproduzível, sem dados reais, com entradas, saídas e evidência segura documentadas.
- **Desbloqueia:** TASK-018.

### TASK-018 — JaCoCo, Sonar, and blocking Quality Gate

- **Objetivo:** bloquear a publicação quando testes ou qualidade mínima não forem atendidos.
- **Contexto:** cobertura e Sonar são parte do conceito de publicação e devem seguir o padrão concreto da fase 4.
- **Artefatos:** configuração JaCoCo no `pom.xml`, `sonar-project.properties`, `docs/qualidade/QUALITY_GATE.md`, `scripts/quality-gate-fixture.sh`, `docs/qualidade/fixtures/low-coverage/` e `docs/qualidade/fixtures/sonar-gate-failed/`, além dos relatórios XML/HTML em `target/site/jacoco/`.
- **Componentes/módulos:** JaCoCo aggregation/report/check com cobertura mínima de linhas de **80%** e branches de **70%**; Sonar project; scanner; gate bloqueante que exige linha ≥80%, branch ≥70%, zero bugs novos, zero vulnerabilidades novas e zero issues novas de severidade blocker/critical; exclusões somente justificadas e fora do domínio.
- **Comandos/verificação:** `mvn -B clean verify`; `mvn -B sonar:sonar -Dsonar.qualitygate.wait=true` em ambiente autorizado; inspecionar `target/site/jacoco/jacoco.xml` e `target/site/jacoco/index.html`; executar `bash scripts/quality-gate-fixture.sh jacoco-below-threshold`, que seleciona o fixture de baixa cobertura e deve terminar diferente de zero com a mensagem do threshold; executar `bash scripts/quality-gate-fixture.sh sonar-gate-failed`, que aponta o scanner para o fixture determinístico de gate `FAILED` e deve terminar diferente de zero por causa de `sonar.qualitygate.wait=true`; conferir os códigos de saída e as evidências em `docs/qualidade/QUALITY_GATE.md`.
- **Critérios de aceitação:** build falha abaixo do threshold; relatório XML e HTML são gerados; `quality-gate-fixture.sh jacoco-below-threshold` reproduz uma falha de cobertura sem alterar o código de produção; `quality-gate-fixture.sh sonar-gate-failed` reproduz um gate Sonar `FAILED` e retorna código diferente de zero por `sonar.qualitygate.wait=true`; nenhum código de negócio é omitido silenciosamente; tokens vêm de secret.
- **Dependências:** TASK-014, TASK-015 e TASK-016.
- **Definition of Done:** JaCoCo, Sonar, threshold e gate bloqueante estão configurados e demonstrados em execução autorizada.
- **Desbloqueia:** TASK-019.

### TASK-019 — GitHub Actions CI for build, tests, coverage, and Sonar

- **Objetivo:** executar automaticamente build, testes, cobertura e Quality Gate em push e pull request.
- **Contexto:** CI valida a aplicação; publicação AWS será um job posterior, separado e autorizado.
- **Artefatos:** `.github/workflows/ci-cd.yml`, configuração Maven/Sonar, `docs/ci/CI_GUIDE.md` e artefatos de cobertura.
- **Componentes/módulos:** runner Java 17; cache Maven; `mvn -B clean verify`; JaCoCo; Sonar; espera do gate; upload de relatórios; permissões mínimas.
- **Comandos/verificação:** `actionlint .github/workflows/ci-cd.yml`; `mvn -B clean verify`; validar execução em push/PR e que o job de validação não possui `sam deploy` ou chaves AWS estáticas.
- **Critérios de aceitação:** push e PR executam Java 17, testes, cobertura e Sonar; falha no Quality Gate falha o workflow; cache e evidências aparecem; secrets não ficam no YAML; deploy não ocorre no job de validação.
- **Dependências:** TASK-018.
- **Definition of Done:** CI reproduzível, com permissões e evidências revisadas, e bloqueia código sem qualidade.
- **Desbloqueia:** TASK-020.

### TASK-020 — SAM/CloudFormation Lambda, API Gateway, DynamoDB, IAM, and CloudWatch

- **Objetivo:** declarar a infraestrutura AWS mínima e de menor privilégio para um único serviço.
- **Contexto:** deploy AWS é obrigatório, mas a infraestrutura não deve copiar funções ou módulos da fase 4.
- **Artefatos:** `infra/template.yaml`, `infra/samconfig.toml`, `infra/policies/lambda-dynamodb-policy.json`, `docs/deploy/STACK_RESOURCES.md` e policy inline da função.
- **Componentes/módulos:** uma Lambda Quarkus; API Gateway; uma tabela DynamoDB e `EntityStateIndex`; parâmetros/outputs; log group CloudWatch; SNS/SES somente opcionais. A role de execução da Lambda permite somente `dynamodb:GetItem`, `PutItem`, `UpdateItem`, `DeleteItem`, `Query` e `TransactWriteItems` nos recursos `${VagaCertaTable.Arn}` e `${VagaCertaTable.Arn}/index/EntityStateIndex`, além de `logs:CreateLogStream` e `logs:PutLogEvents` no recurso `arn:${AWS::Partition}:logs:${AWS::Region}:${AWS::AccountId}:log-group:/aws/lambda/vaga-service-${Environment}:*`; o trust é somente `lambda.amazonaws.com`; não há `iam:*`, `sts:*`, `iam:PassRole`, `dynamodb:Scan`, `dynamodb:CreateTable` ou permissões SNS/SES na role da Lambda.
- **Comandos/verificação:** `mvn -B package -DskipTests`; `sam build --template-file infra/template.yaml --build-dir .aws-sam/build`; `sam validate --template-file infra/template.yaml --lint`; inspecionar `infra/policies/lambda-dynamodb-policy.json` e `infra/template.yaml` para confirmar a allowlist de ações, os ARNs da tabela/index/log group e o trust `lambda.amazonaws.com`; negar qualquer `*` de ação/recurso, `receive-feedback`, `send-notification`, `generate-report`, `local-http`, broker adicional ou segunda tabela.
- **Critérios de aceitação:** template valida e empacota; Lambda/API/tabela/log group têm nomes e parâmetros dedicados; policy não concede `*` desnecessário; outputs incluem URL e tabela; nenhum recurso proibido é declarado.
- **Dependências:** TASK-019 e TASK-013.
- **Definition of Done:** SAM reproduz o único serviço e os recursos mínimos, sem deploy nesta task.
- **Desbloqueia:** TASK-021.

### TASK-021 — CloudWatch logs, metrics, alarms, and redaction

- **Objetivo:** permitir troubleshooting e operação por sinais úteis sem vazar dados sensíveis.
- **Contexto:** observabilidade deve cobrir HTTP, Lambda e negócio, com retenção e alarmes interpretáveis.
- **Artefatos:** instrumentação em `vaga-service/src/main/java/com/fiap/vagacerta/infra/observability/`, recursos no `infra/template.yaml`, `docs/qualidade/MONITORING_GUIDE.md`, `docs/evidence/observability/sample-log.json`, `docs/evidence/observability/business-metrics.json` e testes de logging/métricas.
- **Componentes/módulos:** correlation/request/event/offer IDs; log group com retenção de 30 dias; métricas de latência/erro/oferta/recuperação/retry; alarmes fixos `Api5xxCountAlarm` (metric `Http5xxCount`, `Sum`, `>=5`, período 300s, 1 avaliação), `LambdaErrorsAlarm` (`AWS/Lambda Errors`, `Sum`, `>=3`, 300s, 1 avaliação), `LambdaDurationAlarm` (`Duration`, `p95`, `>=2000ms`, 300s, 2 avaliações) e `NotificationRetryAlarm` (`NotificationRetryCount`, `Sum`, `>=10`, 600s, 1 avaliação), todos com `TreatMissingData=notBreaching` e `AlarmActions` apontando para o parâmetro opcional `AlarmTopicArn` quando fornecido, com o runbook correspondente como ação operacional; redaction de token, e-mail completo e clínica.
- **Comandos/verificação:** `mvn -B -Dtest='*ObservabilityTest' test -Dtest.observability.evidence=docs/evidence/observability/business-metrics.json`; `sam validate --lint`; conferir em `infra/template.yaml` e `docs/qualidade/MONITORING_GUIDE.md` os quatro nomes, métricas, unidades, períodos, contagens, `notBreaching`, target `AlarmTopicArn` e runbook; validar com `jq -e '.metrics | {LiberatedSlotsCount,RecoveredSlotsCount,NotificationRetryCount,Http5xxCount} | all' docs/evidence/observability/business-metrics.json`; revisar a amostra sanitizada.
- **Critérios de aceitação:** uma ocorrência pode ser correlacionada; retenção é 30 dias; métricas têm unidade e dimensão; `ObservabilityTest` emite e registra evidência determinística de `LiberatedSlotsCount` no registro de vaga, `RecoveredSlotsCount` exatamente uma vez no aceite válido, `NotificationRetryCount` em cada retry e `Http5xxCount` em resposta 5xx; os quatro alarmes usam exatamente os valores definidos e notificam `AlarmTopicArn` quando configurado; logs não contêm token, e-mail completo, CPF, clínica ou conteúdo de notificação.
- **Dependências:** TASK-020.
- **Definition of Done:** logging, métricas, alarmes, redaction, retenção e guia operacional são testados.
- **Desbloqueia:** TASK-022.

### TASK-022 — Controlled CD/deploy with OIDC and environments

- **Objetivo:** publicar a stack de demonstração por CI/CD autorizado e sem chaves AWS estáticas.
- **Contexto:** o deploy precisa ser auditável, limitado a branch/ambiente e reversível quando falhar.
- **Artefatos:** job de deploy em `.github/workflows/ci-cd.yml`, `infra/policies/github-actions-deploy-policy.json`, `infra/policies/github-actions-permission-boundary.json`, trust policy documentada em `docs/deploy/OIDC_TRUST_POLICY.md`, `docs/deploy/AWS_DEPLOY_GUIDE.md` e `infra/samconfig.toml`.
- **Componentes/módulos:** GitHub Environment `demo`; `id-token: write`; somente `push` na branch `develop` pode iniciar deploy; trust AWS limitado ao repositório `jeffesa/9ADJT-fase-5` e ao subject OIDC exato `repo:jeffesa/9ADJT-fase-5:environment:demo`; role `GitHubActionsDeployRole` com a permission policy e permission boundary dos artefatos, permitindo somente CloudFormation da stack `vaga-certa-sus-fase5-demo`, bucket/prefixo de artefatos SAM parametrizados, `iam:PassRole` somente para a role de execução da Lambda e leitura dos outputs necessários; nenhuma ação ou recurso amplo; `mvn package`; `sam build`; `sam deploy`; stack fixa `vaga-certa-sus-fase5-demo`; outputs/concurrency `deploy-demo` com um job por vez.
- **Comandos/verificação:** validar YAML e JSON das policies; em ambiente autorizado executar `mvn -B package -DskipTests`; `sam build --template-file infra/template.yaml --build-dir .aws-sam/build`; `sam deploy --template-file .aws-sam/build/template.yaml --config-file infra/samconfig.toml --config-env demo`; conferir que o job exige `github.ref == 'refs/heads/develop'`, `github.event_name == 'push'` e `environment: demo`, que a trust policy aceita somente `aud=sts.amazonaws.com` e o `sub` exato, e que a permission policy/boundary não concede `*`, `iam:PassRole` fora da role Lambda ou acesso fora da stack/bucket/prefixo parametrizados; confirmar stack/output e tratamento de falha.
- **Critérios de aceitação:** somente o evento `push` da branch `develop` no repositório `jeffesa/9ADJT-fase-5`, com o GitHub Environment `demo`, publica a stack `vaga-certa-sus-fase5-demo`; a trust policy permite somente `aud=sts.amazonaws.com` e `sub=repo:jeffesa/9ADJT-fase-5:environment:demo`; a permission policy e a boundary limitam CloudFormation, bucket/prefixo de artefatos e `iam:PassRole` à role Lambda e aos recursos nomeados, sem `Action:*`, `Resource:*` ou ações fora da allowlist; não há `AWS_ACCESS_KEY_ID` estático; concorrência `deploy-demo` evita deploy simultâneo; falha não é reportada como sucesso; stack é dedicada e parametrizada.
- **Dependências:** TASK-019, TASK-020 e TASK-021.
- **Definition of Done:** caminho CD autorizado, reproduzível, auditável e com rollback documentado está pronto.
- **Desbloqueia:** TASK-023.

### TASK-023 — run.sh menu and direct operational commands

- **Objetivo:** fornecer a entrada operacional da fase 4 adaptada ao único serviço e aos ciclos local/AWS.
- **Contexto:** desenvolvedor e operador precisam de menu interativo e comandos diretos, sem scripts destrutivos silenciosos.
- **Artefatos:** `run.sh` e `docs/operation/RUN_COMMANDS.md`.
- **Componentes/módulos:** detecção de Java 17, Maven, AWS CLI, SAM, curl e gh; comandos `deps`, `build`, `tests`, `coverage`, `local-up`, `local-check`, `checks`, `sam-validate`, `package`, `deploy`, `smoke`, `logs`, `rollback` e `destroy` protegido; todas as operações ficam no próprio `run.sh`, sem script auxiliar ambíguo.
- **Comandos/verificação:** `shellcheck run.sh`; `./run.sh help`; executar comandos não destrutivos; testar recusa de destroy/rollback sem confirmação e stack explicitamente confirmada.
- **Critérios de aceitação:** menu e chamadas diretas têm saídas e códigos de erro; Java 17 é detectado; deploy exige autorização; o script não mata processos não pertencentes ao projeto, não remove stack sem confirmação e não aceita stack fora do ambiente configurado.
- **Dependências:** TASK-022.
- **Definition of Done:** menu, detecção, comandos, proteção e documentação funcionam em ambiente limpo.
- **Desbloqueia:** TASK-024.

### TASK-024 — AWS post-deploy smoke tests

- **Objetivo:** verificar após deploy a saúde da API, a autorização e o fluxo de negócio na stack dedicada.
- **Contexto:** smoke pós-deploy deve consumir outputs reais e falhar com diagnóstico quando qualquer status fugir do contrato.
- **Artefatos:** `scripts/smoke-test.sh`, `docs/deploy/POST_DEPLOY_SMOKE.md` e `docs/evidence/aws-smoke/` contendo `run-1.json`, `run-2.json` e `summary.md`, todos sanitizados.
- **Componentes/módulos:** leitura de outputs CloudFormation; curl; `POST /v1/slots`, `POST /v1/interests`, `POST /v1/slots/{slotId}/offer-next`, `POST /v1/offers/{offerId}/decline` ou `/expire`, `POST /v1/slots/{slotId}/reoffer`, `POST /v1/offers/{offerId}/accept`, `POST /v1/offers/{offerId}/notifications/retry` e `GET /v1/metrics/recovered-slots`; rotas não autenticadas/autenticadas.
- **Comandos/verificação:** `STACK_NAME=... ./scripts/smoke-test.sh`; executar com outputs da stack dedicada; validar códigos esperados, logs de correlação e ausência de dado real.
- **Critérios de aceitação:** smoke cobre `401`, autorização, fluxo feliz e expiração/reoferta; falha em qualquer código inesperado; não depende de SNS/SES; não usa produção; grava somente `docs/evidence/aws-smoke/run-1.json`, `run-2.json` e `summary.md` com valores fictícios e redaction; deixa rollback acionável.
- **Dependências:** TASK-023 e TASK-022.
- **Definition of Done:** smoke AWS é repetível, parametrizado por stack e documentado com entradas/saídas esperadas.
- **Desbloqueia:** TASK-025.

### TASK-025 — Rollback, protected destroy, release, and Kanban operations

- **Objetivo:** fechar a operação segura do ciclo de release, rollback, remoção e acompanhamento do Project.
- **Contexto:** deploy sem procedimento de falha e sem confirmação de escopo deixa recurso e histórico em risco.
- **Artefatos:** `docs/operation/RELEASE_CHECKLIST.md`, `docs/operation/ROLLBACK.md`, `docs/operation/KANBAN.md` e referências usadas por `run.sh`.
- **Componentes/módulos:** gatilhos de rollback; confirmação de account/region/stack; CloudFormation rollback; destroy protegido; evidência de build/smoke; valores obrigatórios do Kanban: `Status=To Do` para TASK-001 e TASK-002, `Status=Backlog` para TASK-003 até TASK-026; `Priority=P0` para TASK-001 até TASK-004, `P1` para TASK-005 até TASK-024 e `P2` para TASK-025 e TASK-026; `Size` usa somente `XS|S|M|L|XL`; `Milestone` usa Sprint 1 para TASK-001–002, Sprint 2 para 003–006, Sprint 3 para 007–009, Sprint 4 para 010–012, Sprint 5 para 013–017 e Sprint 6 para 018–026; auditoria.
- **Comandos/verificação:** executar checklist em modo dry-run; validar `./run.sh rollback --help` e `./run.sh destroy --help`; executar `bash scripts/validate-kanban.sh`, que falha se houver task sem `Status`, `Priority`, `Size` ou `Milestone`, se `Status`/`Priority`/`Milestone` divergirem da matriz de `docs/operation/KANBAN.md`, ou se `Size` não estiver em `XS|S|M|L|XL`; conferir Project 16 privado, repositório público, issues e status sem alterar stack não autorizada.
- **Critérios de aceitação:** checklist nomeia pré-condições, comandos, evidências e responsável; rollback tem gatilhos e verificação; destroy exige nome/conta/região/confirmação; `docs/operation/KANBAN.md` contém a matriz completa para TASK-001..026 com `To Do` apenas em 001–002, `Backlog` em 003–026, prioridades `P0` em 001–004, `P1` em 005–024, `P2` em 025–026, um tamanho explícito de `XS|S|M|L|XL` para cada task e os seis milestones; `scripts/validate-kanban.sh` retorna zero para essa matriz e diferente de zero após qualquer divergência; nenhuma operação afeta outra fase.
- **Dependências:** TASK-024.
- **Definition of Done:** documentos operacionais são acionáveis, testados em dry-run e alinhados ao Project 16.
- **Desbloqueia:** TASK-026.

### TASK-026 — README, API, security, operations, and PDF package

- **Objetivo:** publicar documentação executável e o pacote do hackathon sem afirmações não comprovadas.
- **Contexto:** uma pessoa externa precisa entender, executar e avaliar o backend-first sem consultar a conversa.
- **Artefatos:** `README.md`, `docs/README.md`, `docs/API.md`, `docs/SECURITY.md`, `docs/contracts/openapi.yaml`, `docs/deploy/AWS_DEPLOY_GUIDE.md`, `docs/qualidade/MONITORING_GUIDE.md`, `docs/operation/`, `docs/api-collection/`, `docs/hackathon/VAGA-CERTA-SUS-HACKATHON.pdf`, `docs/hackathon/PUBLIC_LINKS.md` e `docs/hackathon/VIDEO_SCRIPT.md`.
- **Componentes/módulos:** comandos Maven/`run.sh`; exemplos curl; OpenAPI; bearer/IAM; DynamoDB; CI/Sonar; deploy/smoke/logs/rollback; relatório PDF em `VAGA-CERTA-SUS-HACKATHON.pdf` com estes sete capítulos e conteúdo mínimo verificável: `1. Problema, hipótese e não escopo` (vaga liberada, atores, exclusões e métrica); `2. Fluxo funcional e regras` (disponibilidade, matching, oferta, estados e reoferta); `3. Arquitetura e desenvolvimento` (Java 17, Quarkus, Clean Architecture, Maven e módulos); `4. API, segurança e dados` (rotas, OpenAPI, principal, IAM, DynamoDB e redaction); `5. Testes e qualidade` (unitário, integração, contrato, E2E, JaCoCo, Sonar e Quality Gate); `6. Deploy e operação AWS` (SAM, Lambda, API Gateway, CloudWatch, CI/CD, OIDC, smoke e rollback); `7. Demonstração, evidências e limitações` (resultados observados, links, vídeos, dados fictícios e ausência de impacto clínico validado); roteiro e links de dois vídeos de até oito minutos em `VIDEO_SCRIPT.md`; URLs de leitura pública sem permissão de edição em `PUBLIC_LINKS.md`.
- **Comandos/verificação:** executar os comandos documentados; validar OpenAPI; executar `test -s docs/hackathon/VAGA-CERTA-SUS-HACKATHON.pdf`; `bash -o errexit -o nounset -o pipefail -c 'text=$(pdftotext docs/hackathon/VAGA-CERTA-SUS-HACKATHON.pdf -); for heading in "1. Problema, hipótese e não escopo" "2. Fluxo funcional e regras" "3. Arquitetura e desenvolvimento" "4. API, segurança e dados" "5. Testes e qualidade" "6. Deploy e operação AWS" "7. Demonstração, evidências e limitações"; do grep -Fq "$heading" <<<"$text"; done; for phrase in "vagas recuperadas" "Java 17" "Quality Gate" "OIDC" "rollback" "dados fictícios"; do grep -Fq "$phrase" <<<"$text"; done'`; conferir em `VIDEO_SCRIPT.md` os dois vídeos; testar cada URL de `PUBLIC_LINKS.md` sem credencial de edição; executar `git diff --check` e procurar secrets/dados reais.
- **Critérios de aceitação:** README leva a uma demonstração reproduzível; API lista requests, respostas e erros; segurança explica principal/IAM/redaction; operação explica deploy/monitoramento/rollback/destroy; PDF não promete integração clínica, ML ou impacto não medido; links funcionam sem permissão de edição.
- **Dependências:** TASK-025 e TASK-001.
- **Definition of Done:** documentação, pacote PDF/hackathon, links e exemplos estão completos, revisados e sem segredo.
- **Desbloqueia:** release do MVP backend-first Vaga Certa SUS.

## 4. Governança, issues e Project 16

Este arquivo é a fonte de verdade. As 24 issues abertas existentes são atualizadas, duas novas issues são criadas para TASK-015 e TASK-018, e a issue histórica fechada #18 permanece fechada, com seu histórico preservado e referência textual à TASK-013 canônica. A decomposição final tem exatamente 26 tasks e uma issue aberta para cada TASK-001 a TASK-026.

Mapeamento preservado: `#1→001`, `#2→002`, `#3→003`, `#4→004`, `#5→005`, `#6→006`, `#7→008`, `#8→009`, `#9→020`, `#10→010`, `#11→011`, `#12→012`, `#13→013`, `#14→016`, `#15→017`, `#16→021`, `#17→007`, `#19→019`, `#20→022`, `#21→023`, `#22→024`, `#23→026`, `#24→025`, `#25→014`; as novas issues são TASK-015 e TASK-018. Dependências permanecem em texto no backlog e nos corpos, sem links rígidos.

Milestones: Sprint 1 — TASK-001–002; Sprint 2 — TASK-003–006; Sprint 3 — TASK-007–009; Sprint 4 — TASK-010–012; Sprint 5 — TASK-013–017; Sprint 6 — TASK-018–026. Labels combinam tipo técnico (`infra`, `feature`, `security`, `test`, `reliability`, `docs`), épico e `priority: high/medium/low`, sem um segundo identificador de task. O Project 16 usa somente os campos existentes: TASK-001/002 em `To Do`, posteriores em `Backlog`; `P0` para foundation/architecture/ports, `P1` para implementação, testes, qualidade, AWS e reliability, `P2` para release/documentação de apoio; tamanhos somente `XS/S/M/L/XL` conforme o trabalho.

## 5. Verificação e limite desta fase

Esta fase não executa Maven, SAM, AWS, deploy ou smoke real, porque os artefatos de implementação ainda não existem. Os comandos nas tasks são o contrato para a implementação posterior.

Após sincronizar backlog, issues e Project, verificar:

```bash
git -C /Users/jefferson/Documents/FIAP/fase-5 diff --check
git -C /Users/jefferson/Documents/FIAP/fase-5 diff --name-only
gh issue list --repo jeffesa/9ADJT-fase-5 --state all --limit 100 --json number,title,state
gh project item-list 16 --owner jeffesa --format json
gh project field-list 16 --owner jeffesa --format json
gh repo view jeffesa/9ADJT-fase-5 --json isPrivate,description,defaultBranchRef
for p in /Users/jefferson/Documents/FIAP/fase-1 /Users/jefferson/Documents/FIAP/fase-2 /Users/jefferson/Documents/FIAP/fase-3 /Users/jefferson/Documents/FIAP/fase-4; do git -C "$p" status --short --branch; done
```

O commit e o push desta tarefa devem conter somente `docs/planejamento/BACKLOG.md`. `.agents`, credenciais, exports de issues e qualquer alteração pré-existente não entram no stage. O gate independente deve revisar cada task individualmente contra os campos obrigatórios, a cobertura executável da fase 4 e os critérios de issue/Project; qualquer finding exige correção antes do veredito `APPROVED`.
![alt text](image.png)