# BACKLOG — Vaga Certa SUS | Fase 5

> Backlog executável do MVP backend-first do Hackaton-9ADJT. Este arquivo é a fonte de verdade para a implementação futura e para a sincronização das issues e do GitHub Project 16.
>
> **Limite desta fase:** somente planejamento e sincronização documental. Não criar agora código, `pom.xml`, Java, `run.sh`, workflow, template SAM, infraestrutura, segredo ou deploy. A execução futura será um único serviço `vaga-service`, Java 17, Quarkus 3.8.4, com deploy AWS demonstrável.
>
> **Repositório e projeto:** `jeffesa/9ADJT-fase-5` permanece público, o Project 16 permanece privado e `develop` é a branch de publicação. Dependências são texto deliberado, sem links rígidos entre issues.

## Regra global de idioma

Tasks, critérios de aceitação e documentação de planejamento devem ser escritos em português. Artefatos e identificadores técnicos devem permanecer em inglês, incluindo nomes de arquivos de código, diretórios técnicos, packages, classes, métodos, variáveis, comentários, testes, endpoints, campos, eventos, estados, tabelas, índices, recursos AWS, scripts, variáveis de ambiente e configurações técnicas.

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

Inclui uma API backend-first, um serviço `vaga-service`, uma a cinco janelas de disponibilidade, compatibilidade explicável por unidade/serviço/intervalo, oferta expirável, recusa, expiração, reoferta controlada, expiração e reoferta automáticas pelo Scheduler global do EventBridge `rate(5 minutes)`, evento `OFFER_CREATED`, adapter demonstrativo de e-mail, métrica de vagas recuperadas, bearer token de demonstração, dados fictícios, Java 17/Quarkus, DynamoDB, Lambda, API Gateway, CloudWatch, IAM, CI/CD, Sonar/JaCoCo/Quality Gate, SAM, smoke tests, rollback, `run.sh` e documentação operacional. O processamento agendado é idempotente, usa paginação e limite por execução, busca baixo custo e operação dentro do Free Tier como objetivo, sem prometer custo zero, e não cria Scheduler por vaga.

Ficam fora: frontend e aplicativo; triagem, diagnóstico, urgência, recomendação médica ou prioridade clínica; prontuário, sintomas, CPF, cartão SUS e dados clínicos; geolocalização, rotas e transporte; machine learning, pontuação opaca e otimização complexa; integração nacional, regulação ou agenda oficial; múltiplos canais; catálogo nacional; CRUD de consultas; EventBridge Event Bus, EventBridge Pipes, SQS, RabbitMQ, Step Functions, GraphQL, broker adicional ou múltiplas bases. Os módulos `receive-feedback`, `send-notification`, `generate-report` e `local-http` da fase 4 não serão copiados. SNS e SES continuam adapters condicionais e nunca pré-requisitos do núcleo, do build ou do deploy principal.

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

A implementação terá um único módulo de negócio `vaga-service`, Java 17, Maven e Quarkus 3.8.4, em Clean Architecture (`infra → application → domain`). O domínio não terá anotações de framework. O caminho AWS será EventBridge Scheduler global `rate(5 minutes)` → Lambda Quarkus do `vaga-service`, além de API Gateway → Lambda Quarkus → DynamoDB, com CloudWatch e IAM de menor privilégio. A Lambda verificará ofertas expiradas e executará expiração e reoferta automática com idempotência, paginação e limite por execução. O Scheduler não será criado por vaga. O objetivo operacional é manter baixo custo e permanecer dentro do Free Tier, sem prometer custo zero. A referência concreta de desenvolvimento é a fase 4, adaptada ao único serviço: POM pai/filho, profiles, compilação, menu `run.sh`, testes, JaCoCo/Sonar Quality Gate, CI, SAM, OIDC, logs, métricas, alarmes, smoke, rollback, remoção protegida e documentação.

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

Cada task usa somente um título no infinitivo, uma descrição curta e critérios de aceitação em checklist. Dependências, arquivos, comandos, configurações e resultados verificáveis permanecem nos critérios.

### [TASK-001] Criar fundação Maven, Quarkus e Java 17

📋 Descrição

Criar a base compilável do único serviço `vaga-service` para iniciar o desenvolvimento com Java 17, Quarkus 3.8.4 e perfis executáveis. Depender de nenhuma task e preparar a TASK-002.

✅ Critérios de Aceitação

- [ ] Criar `pom.xml` raiz com `<modules><module>vaga-service</module></modules>`, `vaga-service/pom.xml`, os quatro arquivos `application*.properties` e `ProfileConfigurationTest.java` para disponibilizar a fundação compilável do único serviço.
- [ ] Configurar Quarkus BOM 3.8.4, Java 17 e extensões REST JSON, OpenAPI, Bean Validation, Lambda e DynamoDB para compilar o serviço; manter SNS/SES fora das dependências obrigatórias.
- [ ] Configurar `dev` com `vaga.persistence.adapter=localstack`, `http://localhost:4566` e `us-east-1`; configurar `test` com `mock` sem endpoint AWS; configurar `prod` com `dynamodb`, exigir `AWS_REGION` e não apontar para localhost para separar os ambientes sem risco de usar AWS em teste.
- [ ] Executar `java -version`, `mvn -B clean compile`, os builds `-Pdev`/`-Ptest` e o `ProfileConfigurationTest` com e sem `AWS_REGION`, para fazer a execução sem região falhar no bootstrap e mencionar a região ausente.
- [ ] Configurar `.gitignore` para `target/`, `.idea/`, `.DS_Store`, `.env` e `.aws/` para proteger artefatos e segredos locais, e confirmar que nenhum módulo `receive-feedback`, `send-notification`, `generate-report` ou `local-http` foi criado.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-002] Definir arquitetura limpa e perfis executáveis

📋 Descrição

Definir a direção `infra → application → domain` e a composição que troca fake por DynamoDB sem acoplar o domínio a Quarkus ou AWS. Depender da TASK-001 e preparar a TASK-003.

✅ Critérios de Aceitação

- [ ] Criar os pacotes `domain/`, `application/` e `infra/`, o composition root e `CleanArchitectureTest.java` para estabelecer a composição do serviço e verificar porta, tabela e logging por profile.
- [ ] Configurar `dev` para LocalStack em `http://localhost:4566` com `localstack`, `test` para `mock` sem endpoint AWS e `prod` para `dynamodb` com `AWS_REGION` obrigatório e sem endpoint local para confirmar a seleção segura de cada adapter.
- [ ] Executar `mvn -B clean verify`, `mvn -B -Dtest=CleanArchitectureTest test`, os testes `-Pdev`/`-Ptest` e o compile `-Pprod -DskipTests` para confirmar a direção de dependências e a configuração de cada profile.
- [ ] Verificar automaticamente que o domínio não importa Quarkus, AWS ou HTTP e que nenhum adapter aparece no domínio.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-003] Implementar entidades, estados, valores e invariantes

📋 Descrição

Implementar o modelo de domínio que torna a recuperação de vaga determinística e explicável, sem HTTP, AWS ou anotações de framework. Depender da TASK-002 e preparar a TASK-004.

✅ Critérios de Aceitação

- [ ] Criar `LiberatedSlot`, `WaitingInterest`, `SlotOffer`, value objects de unidade, serviço e janela, enums e transições em `vaga-service/src/main/java/com/fiap/vagacerta/domain/{slot,interest,offer,shared}/` para representar o fluxo de recuperação no domínio.
- [ ] Usar `Instant` UTC e `Clock` injetável, aceitar de uma a cinco janelas, validar duração e usar intervalos semiabertos `[start,end)` para produzir matching determinístico nas fronteiras de horário.
- [ ] Implementar `AVAILABLE → OFFERED → RECOVERED`, retorno a `AVAILABLE` em recusa/expiração, `WAITING → OFFERED → FULFILLED` ou retorno a `WAITING`, e `PENDING → ACCEPTED|DECLINED|EXPIRED` sem reabrir oferta encerrada.
- [ ] Executar `mvn -B -pl vaga-service -Dtest='*DomainTest' test` e testar entradas inválidas, transições legais/ilegais, `now < expiresAt` e `now == expiresAt` como `EXPIRED`.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-004] Definir portas de aplicação e composição

📋 Descrição

Definir contratos de entrada e saída para executar os casos de uso sem acoplar regras a adapters. Depender da TASK-003 e preparar a TASK-005.

✅ Critérios de Aceitação

- [ ] Criar portas em `vaga-service/src/main/java/com/fiap/vagacerta/application/port/{in,out}/`, `Principal.java` e a composição em `infra/config/` para separar casos de uso, autenticação e adapters.
- [ ] Definir gateways de vaga, interesse, oferta e métrica, operação atômica, `Clock`, `EventPublisher`, `NotificationSender` e `AuthenticationPort` para permitir implementações fake e AWS com contratos estáveis.
- [ ] Derivar `patientId`, `actorId` e `unitId` do principal autenticado, sem colocar token no domínio, e declarar entradas, saídas e erros explícitos.
- [ ] Executar `mvn -B clean verify` e testes de contrato sem AWS/HTTP; verificar que regras não aparecem em adapters e que a direção de dependências permanece válida.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-005] Implementar casos de uso e orquestração de matching

📋 Descrição

Implementar a coordenação do fluxo de vaga, disponibilidade, oferta, reoferta, aceite, recusa, expiração e métrica sobre as portas definidas, incluindo a execução automática acionada pelo Scheduler global. Depender da TASK-004 e preparar a TASK-006.

✅ Critérios de Aceitação

- [ ] Implementar os casos de criar vaga, declarar disponibilidade, executar `offer-next`, aceitar, recusar, expirar, reofertar, retirar interesse e consultar métrica em `application/usecase/` e `application/service/` para executar o primeiro fluxo completo.
- [ ] Selecionar o primeiro compatível por `enteredAt` e `interestId`, comparar unidade/serviço/intervalo, limitar cada tentativa a 100 candidatos e não repetir paciente ou interesse para a mesma vaga.
- [ ] Criar oferta com `expiresAt`, publicar evento/notificação pelos ports e garantir no máximo uma oferta pendente por vaga.
- [ ] Executar pela Lambda do `vaga-service` a verificação automática de ofertas expiradas acionada pelo Scheduler global `rate(5 minutes)`, expirar e reofertar sem efeitos duplicados, com idempotência por vaga/oferta e limite por execução.
- [ ] Executar `mvn -B -Dtest='*UseCaseTest' test` com `Clock` determinístico e cobrir candidato incompatível, ordenação, fronteira de expiração, aceite, reoferta e concorrência simulada; manter a aplicação sem AWS/JAX-RS.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-006] Implementar persistência fake e MVP local determinístico

📋 Descrição

Implementar gateways em memória para executar o fluxo completo antes da persistência AWS e registrar as diferenças permitidas para DynamoDB. Depender da TASK-005 e preparar a TASK-007.

✅ Critérios de Aceitação

- [ ] Criar fakes de vagas, interesses, ofertas, eventos e notificações em `infra/fake/`, com operação atômica, cursor, paginação e controle de duplicidade para reproduzir o MVP sem AWS.
- [ ] Criar `docs/testing/FAKE_BEHAVIOR.md` e fixtures que comparem fake e DynamoDB por cenário permitido para tornar explícitas as diferenças aceitáveis.
- [ ] Executar `mvn -B clean verify` e o fluxo local com `Clock` fixo; cobrir concorrência, no-op idempotente, paginação, limite de 100 candidatos e reinício do processo.
- [ ] Garantir que criar, retirar e aceitar não produzam estados impossíveis, que chamadas concorrentes não recuperem a mesma vaga e que a paginação não perca nem duplique item.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-007] Expor API REST, OpenAPI, validação e envelopes de erro

📋 Descrição

Expor o fluxo backend-first em API REST versionada, validada e verificável por contrato, sem colocar matching ou autorização dentro dos handlers. Depender da TASK-006 e preparar a TASK-008.

✅ Critérios de Aceitação

- [ ] Criar resources, DTOs e mappers em `infra/http/`, `META-INF/openapi.yaml`, `docs/API.md`, Bean Validation, `X-Request-Id` e envelope RFC 7807-style para expor contratos HTTP consistentes.
- [ ] Expor `POST /v1/slots`, `POST /v1/interests`, `DELETE /v1/interests/{interestId}`, `POST /v1/slots/{slotId}/offer-next`, aceite, recusa, expiração, reoferta, retry de notificação, `GET /v1/offers` e `GET /v1/metrics/recovered-slots` com os contratos e status definidos na seção de produto para cobrir o fluxo canônico.
- [ ] Documentar requests, respostas, `201/204/200/202`, `400`, `404` e `409`; incluir no erro `type`, `title`, `status`, `detail`, `instance` e request ID.
- [ ] Executar `mvn -B -Dtest='*HttpTest' test`, validar OpenAPI e executar exemplos `curl`; manter `401/403` para a TASK-008 e nenhum teste desta task exigir bearer.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-008] Implementar autenticação Bearer e autorização por ator

📋 Descrição

Impedir falsificação de identidade, paciente ou unidade e limitar cada operação ao ator autorizado pelo principal autenticado. Depender da TASK-007 e preparar a TASK-009.

✅ Critérios de Aceitação

- [ ] Criar o bearer resolver, `Principal`, políticas e testes em `infra/security/`, `application` e `docs/SECURITY.md` para controlar identidade, ownership e escopo por unidade.
- [ ] Derivar `patientId`, `actorId` e `unitId` do token; ignorar ou rejeitar esses campos quando enviados no corpo; aplicar ownership do paciente e escopo do operador por unidade.
- [ ] Testar token ausente/inválido, paciente alheio, operador de outra unidade, recurso inexistente e conflito, com matriz consistente de `401/403/404/409`.
- [ ] Executar `mvn -B -Dtest='*SecurityTest' test`, aplicar redaction e impedir token, e-mail completo e dado clínico em respostas/logs; carregar segredos somente de configuração não versionada.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-009] Preparar fixtures locais e procedimento de reset

📋 Descrição

Preparar uma demonstração local repetível com dados fictícios, sem criar endpoints de seed ou reset. Depender da TASK-008 e preparar a TASK-010.

✅ Critérios de Aceitação

- [ ] Criar `docs/demo/fixtures.md`, `docs/api-collection/local-scenario.json`, `scripts/local-scenario.sh`, `docs/demo/reset.md` e `docs/demo/application-test.properties.example` para permitir a repetição local sem dados reais.
- [ ] Usar somente fixtures `example.org` para criar vaga, disponibilidade e oferta, controlar expiração e executar a sequência documentada para obter uma demonstração determinística.
- [ ] Executar `bash scripts/local-scenario.sh` duas vezes após reiniciar o processo e verificar resultado determinístico, sem rota seed/reset.
- [ ] Executar `git grep` para confirmar ausência de tokens reais e registrar reset como reinício/limpeza local, sem segredo versionado.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-010] Publicar contrato e evento OFFER_CREATED

📋 Descrição

Publicar `OFFER_CREATED` depois de persistir a oferta, com payload seguro, estados separados e idempotência por `eventId`. Depender da TASK-009 e preparar a TASK-011.

✅ Critérios de Aceitação

- [ ] Criar contrato e serialização em `application/event/`, `EventRecordStore.java`, `infra/messaging/`, `docs/contracts/events.md` e testes; persistir antes de publicar para impedir evento sem oferta persistida.
- [ ] Criar `EVENT#{eventId}` com `eventStatus` `PENDING|PUBLISHED|RETRY_REQUIRED|FAILED`, contador, `nextAttemptAt` e retenção terminal de 30 dias; manter `notificationStatus` em registro distinto para separar os ciclos de entrega.
- [ ] Publicar payload mínimo de offer/slot/patient reference sem token, clínica ou e-mail completo; configurar `vaga.test.failure-injection=off|event-before-publish|event-after-publish|notification-temporary|notification-permanent` somente em teste, com `off` como padrão.
- [ ] Executar `mvn -B -Dtest='*EventTest' test` e os modos `event-before-publish`/`event-after-publish`, reenviar o mesmo `eventId` e verificar `RETRY_REQUIRED`, `FAILED`, `PUBLISHED` e ausência de seam no profile prod.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-011] Implementar adapter condicional de notificação

📋 Descrição

Implementar a notificação demonstrativa após a publicação e manter SNS/SES opcionais, isolados e substituíveis. Depender da TASK-010 e preparar a TASK-012.

✅ Critérios de Aceitação

- [ ] Criar `NotificationSender`, sender local, adapters opcionais SES/SNS, template seguro e classificação de falha em `infra/notification/` para notificar sem tornar o núcleo dependente de AWS.
- [ ] Configurar o sender em `application-*.properties` para iniciar somente em `PUBLISHED`, não duplicar por `eventId` e não desfazer a oferta quando a notificação falhar.
- [ ] Executar `mvn -B clean verify` sem credenciais AWS e testar falhas temporárias/permanentes; manter build e deploy principal sem requisito de SES/SNS.
- [ ] Documentar `docs/contracts/notifications.md` e manter a mensagem limitada a dados necessários e fictícios.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-012] Implementar retry, idempotência e estados de entrega

📋 Descrição

Implementar reprocessamento seguro para eventos e notificações repetidos ou falhos, com estados independentes e entrega ao menos uma vez. Depender da TASK-011 e preparar a TASK-013.

✅ Critérios de Aceitação

- [ ] Criar retry em `application/retry/`, `NotificationRecordStore.java`, atualizações condicionais e `docs/operation/DELIVERY_STATES.md` para reprocessar falhas sem repetir efeitos concluídos.
- [ ] Armazenar `EVENT#{eventId}` com `eventStatus` e `NOTIFY#{eventId}` com `notificationStatus` `PENDING|SENT|RETRY_REQUIRED|FAILED`, ambos com contador, `nextAttemptAt` e retenção terminal de 30 dias.
- [ ] Limitar a duas tentativas por estágio e implementar `PENDING → RETRY_REQUIRED → PUBLISHED|FAILED` para evento e `PENDING → RETRY_REQUIRED → SENT|FAILED` para notificação, com idempotência por `eventId`.
- [ ] Executar `mvn -B -Dtest='*RetryTest' test` e testar falha temporária/permanente, duplicidade, corrida, oferta encerrada e retry concluído; manter oferta válida quando a notificação falhar.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-013] Implementar modelo DynamoDB, índices, paginação e transações

📋 Descrição

Implementar o adapter DynamoDB sem alterar regras, contratos ou resultados do fake, com projeção de disponibilidade, ordenação, paginação, idempotência e proteção contra corridas para o processamento automático. Depender das TASK-012 e TASK-006 e preparar a TASK-014.

✅ Critérios de Aceitação

- [ ] Criar o adapter em `infra/persistence/dynamodb/`, `infra/template.yaml` e `docs/architecture/DYNAMODB.md`, e usar `VagaCertaTable` com `PK`/`SK` String/String para materializar a persistência canônica.
- [ ] Gravar slot, interest, offer, evento e notificação em itens próprios com `SK=META`, usar `SLOT#`, `INTEREST#`, `OFFER#`, `EVENT#` e `NOTIFY#`, e criar `AVAIL#<unitId>#<serviceCode>#<yyyy-MM-dd>` com `SK=<enteredAt>#<interestId>#<windowId>` para cada data UTC de `[windowStart,windowEnd)` para consultar candidatos na ordem correta.
- [ ] Configurar `EntityStateIndex` em `GSI1PK/GSI1SK` com projeção `INCLUDE`, apagar referências antigas e gravar novas em operação condicional/transacional; manter estados de evento e notificação em records distintos para proteger unicidade e diagnóstico.
- [ ] Usar `Query` sem `Scan`, deduplicar interesses de várias datas, limitar a 100 interesses distintos por execução do Scheduler, preservar cursor, tornar a expiração/reoferta idempotente e testar exatamente cada par PK/SK, rejeitando chave com dois tipos.
- [ ] Executar `mvn -B -Dtest='*Dynamo*Test' test` e validar condições, transações, paginação, corrida aceite/expiração e equivalência fake/Dynamo; criar somente uma tabela.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-014] Consolidar testes unitários e de aplicação

📋 Descrição

Consolidar a suíte determinística das regras, casos de uso, fakes, eventos, autorização e métricas sem credenciais AWS. Depender da TASK-013 e preparar a TASK-015.

✅ Critérios de Aceitação

- [ ] Organizar testes JUnit 5, mocks/fakes, `Clock` fixo e fixtures em `src/test/java/com/fiap/vagacerta/{domain,application,infra/fake}/` para cobrir regras sem credenciais AWS.
- [ ] Cobrir transições, matching, autorização, métricas, retry/idempotência, persistência em memória, `now == expiresAt`, ordem e duplicidade para detectar regressões nas regras do MVP.
- [ ] Executar `mvn -B clean verify` sem `AWS_ACCESS_KEY_ID` ou credenciais e confirmar relatórios em `vaga-service/target/surefire-reports/` para provar a suíte local sem acesso AWS.
- [ ] Confirmar que nenhum teste acessa AWS e que JaCoCo não é configurado nesta task; deixar a geração de JaCoCo exclusivamente para a TASK-018.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-015] Executar testes de integração compatíveis com DynamoDB

📋 Descrição

Executar o adapter DynamoDB em ambiente local compatível antes da AWS e comparar seus resultados com o fake. Depender das TASK-013 e TASK-014 e preparar a TASK-016.

✅ Critérios de Aceitação

- [ ] Criar testes em `src/test/java/com/fiap/vagacerta/infra/persistence/integration/`, profile Maven `integration`, `docker-compose.test.yml`, `docs/testing/PERSISTENCE_TESTS.md` e `docs/evidence/persistence/README.md` para validar o adapter em ambiente local compatível.
- [ ] Configurar DynamoDB Local na porta `8000`, endpoint `http://localhost:8000`, região `us-east-1`, credenciais locais `test`, criação de tabela/GSI, fixtures e limpeza por teste, sem AWS real, para reproduzir transações com segurança.
- [ ] Executar o wrapper com `docker compose ... up -d` e `mvn -B -Pintegration -pl vaga-service verify`, ativar somente testes de integração, encerrar o compose com `trap` em sucesso ou falha e preservar o código do Maven para comprovar a limpeza do ambiente.
- [ ] Verificar condição, `TransactWriteItems`, projeção, cursor, limite 100, corrida e equivalência fake/adapter; documentar o profile e a ausência de AWS real.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-016] Validar contrato HTTP e segurança

📋 Descrição

Validar pela fronteira HTTP o contrato, a segurança, a serialização, os cursores e o redaction reais. Depender da TASK-015 e preparar a TASK-017.

✅ Critérios de Aceitação

- [ ] Criar testes Quarkus em `src/test/java/com/fiap/vagacerta/infra/http/`, fixtures OpenAPI e `docs/testing/HTTP_CONTRACT_TESTS.md` para verificar serialização e segurança na fronteira HTTP.
- [ ] Validar requests/responses JSON, Bean Validation, principal derivado, envelopes, cursor, limite, expiração, autorização e `POST /v1/offers/{offerId}/notifications/retry`.
- [ ] Executar `mvn -B -Dtest='*ContractTest,*HttpSecurityTest' test`, validar OpenAPI e cobrir a matriz `401/403/404/409` para todos os endpoints.
- [ ] Verificar que nenhum retorno inesperado é `501`, que campos de identidade do corpo não alteram o principal, que cursor/redaction funcionam e que status/envelope coincidem com OpenAPI.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-017] Executar smoke test local ponta a ponta

📋 Descrição

Executar duas vezes o fluxo completo local para demonstrar recuperação explicável sem frontend e sem dados reais. Depender da TASK-016 e preparar a TASK-018.

✅ Critérios de Aceitação

- [ ] Criar `scripts/local-smoke-test.sh`, `docs/demo/LOCAL_SMOKE.md` e evidências sanitizadas `docs/evidence/local-smoke/{run-1.json,run-2.json,summary.md}` para registrar duas execuções reproduzíveis do fluxo local.
- [ ] Executar a sequência de criar vaga, declarar interesse, chamar `offer-next`, recusar/expirar, reofertar, aceitar, repetir retry e consultar `GET /v1/metrics/recovered-slots` por `curl`, com reinício entre as duas execuções para confirmar o fluxo completo.
- [ ] Executar `./scripts/local-smoke-test.sh` e os modos `notification-temporary` e `event-after-publish`, sempre com `off` como padrão e sem configuração de falha no profile prod para demonstrar retry determinístico sem alterar o comportamento normal.
- [ ] Verificar oferta explicável por unidade/serviço/janela, reoferta sem repetição, aceite único, retry idempotente, métrica consistente, falha em status inesperado, token ausente, ator proibido e ausência de `501`.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-018] Configurar JaCoCo, Sonar e Quality Gate bloqueante

📋 Descrição

Configurar cobertura e análise de qualidade para bloquear publicação abaixo dos limites aprovados. Depender das TASK-014, TASK-015 e TASK-016 e preparar a TASK-019.

✅ Critérios de Aceitação

- [ ] Configurar JaCoCo aggregation/report/check com linha mínima de 80% e branch mínima de 70% no `pom.xml`, além de `sonar-project.properties`, para bloquear a publicação abaixo da cobertura aprovada.
- [ ] Criar `docs/qualidade/QUALITY_GATE.md`, `scripts/quality-gate-fixture.sh`, fixtures de baixa cobertura e gate Sonar falho, e preservar relatórios em `target/site/jacoco/` para demonstrar as falhas de qualidade.
- [ ] Exigir zero bugs novos, zero vulnerabilidades novas e zero issues novas blocker/critical, com exclusões justificadas e fora do domínio; carregar tokens de secret.
- [ ] Executar `mvn -B clean verify`, `mvn -B sonar:sonar -Dsonar.qualitygate.wait=true` quando autorizado e validar XML/HTML; fazer os dois fixtures retornarem código diferente de zero com a causa esperada sem alterar produção.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-019] Configurar CI GitHub Actions para build, testes, cobertura e Sonar

📋 Descrição

Configurar a validação automática no push e pull request, separada da publicação AWS. Depender da TASK-018 e preparar a TASK-020.

✅ Critérios de Aceitação

- [ ] Criar `.github/workflows/ci-cd.yml`, `docs/ci/CI_GUIDE.md` e artefatos de cobertura com runner Java 17, cache Maven, `mvn -B clean verify`, JaCoCo, Sonar e espera do gate para validar push e pull request.
- [ ] Configurar upload de relatórios, permissões mínimas e execução em push/PR; fazer falha no Quality Gate falhar o workflow.
- [ ] Executar `actionlint .github/workflows/ci-cd.yml` e `mvn -B clean verify`; verificar que o job de validação não possui `sam deploy` nem chaves AWS estáticas.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-020] Declarar infraestrutura SAM para Lambda, API Gateway, DynamoDB, IAM e CloudWatch

📋 Descrição

Declarar a infraestrutura AWS mínima e de menor privilégio para o único serviço, incluindo um Scheduler global do EventBridge a cada cinco minutos, sem copiar funções ou módulos da fase 4. Depender das TASK-019 e TASK-013 e preparar a TASK-021.

✅ Critérios de Aceitação

- [ ] Criar `infra/template.yaml`, `infra/samconfig.toml`, `infra/policies/lambda-dynamodb-policy.json` e `docs/deploy/STACK_RESOURCES.md` com uma Lambda Quarkus, API Gateway, uma `VagaCertaTable`, `EntityStateIndex`, um Scheduler global do EventBridge com expressão `rate(5 minutes)`, role mínima para invocar a Lambda, parâmetros/outputs e log group CloudWatch para declarar somente a infraestrutura do serviço; não criar Scheduler por vaga.
- [ ] Permitir na role da Lambda somente `dynamodb:GetItem`, `PutItem`, `UpdateItem`, `DeleteItem`, `Query`, `TransactWriteItems`, `logs:CreateLogStream` e `logs:PutLogEvents` nos ARNs da tabela/index/log group; permitir ao Scheduler somente a invocação da Lambda com trust restrito ao serviço necessário e proteger a configuração contra execução duplicada.
- [ ] Proibir `iam:*`, `sts:*`, `iam:PassRole`, `dynamodb:Scan`, `dynamodb:CreateTable`, permissões SNS/SES, `Action:*`, `Resource:*`, segunda tabela, Scheduler por vaga e os módulos `receive-feedback`, `send-notification`, `generate-report`, `local-http`; definir baixo custo e operação dentro do Free Tier como objetivo, sem prometer custo zero.
- [ ] Executar `mvn -B package -DskipTests`, `sam build --template-file infra/template.yaml --build-dir .aws-sam/build` e `sam validate --template-file infra/template.yaml --lint`; confirmar URL, tabela e Scheduler nos outputs e não fazer deploy nesta task.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-021] Configurar logs, métricas, alarmes e redaction no CloudWatch

📋 Descrição

Configurar observabilidade útil para HTTP, Lambda e execução automática do Scheduler sem expor dados sensíveis. Depender da TASK-020 e preparar a TASK-022.

✅ Critérios de Aceitação

- [ ] Instrumentar `infra/observability/`, recursos no template, `docs/qualidade/MONITORING_GUIDE.md`, amostras sanitizadas e testes para correlacionar request, event, offer e execução do Scheduler durante o diagnóstico.
- [ ] Configurar retenção de 30 dias e métricas com unidade/dimensão para latência, erro, oferta, recuperação, expiração, reoferta e retry, e incluir `LiberatedSlotsCount`, `RecoveredSlotsCount`, `NotificationRetryCount`, `ExpiredOffersCount`, `ReofferCount`, `SchedulerInvocationCount` e `Http5xxCount` para medir o fluxo sem dados sensíveis.
- [ ] Registrar sucesso, falha, duração, paginação, limite atingido e idempotência de cada execução do Scheduler `rate(5 minutes)`, com alarmes acionáveis e sem duplicar efeitos de negócio.
- [ ] Criar `Api5xxCountAlarm` (`Http5xxCount`, `Sum`, `>=5`, 300s/1), `LambdaErrorsAlarm` (`Errors`, `Sum`, `>=3`, 300s/1), `LambdaDurationAlarm` (`Duration`, `p95`, `>=2000ms`, 300s/2) e `NotificationRetryAlarm` (`NotificationRetryCount`, `Sum`, `>=10`, 600s/1), todos com `TreatMissingData=notBreaching` e `AlarmTopicArn` opcional.
- [ ] Executar `mvn -B -Dtest='*ObservabilityTest' test -Dtest.observability.evidence=docs/evidence/observability/business-metrics.json`, `sam validate --lint` e a validação `jq` dos quatro nomes.
- [ ] Registrar uma vez `RecoveredSlotsCount` no aceite válido, cada retry e cada 5xx; remover token, e-mail completo, CPF, clínica e conteúdo de notificação dos logs e evidências.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-022] Configurar CD controlado com OIDC e ambientes

📋 Descrição

Configurar publicação auditável e reversível da stack de demonstração, sem chaves AWS estáticas. Depender das TASK-019, TASK-020 e TASK-021 e preparar a TASK-023.

✅ Critérios de Aceitação

- [ ] Configurar no `.github/workflows/ci-cd.yml` o job com `id-token: write`, GitHub Environment `demo`, `environment: demo`, concorrência `deploy-demo` e execução somente em `push` para `refs/heads/develop` para impedir deploy fora do escopo autorizado.
- [ ] Criar as policies em `infra/policies/github-actions-deploy-policy.json` e `github-actions-permission-boundary.json`, a trust documentada em `docs/deploy/OIDC_TRUST_POLICY.md` e o guia `AWS_DEPLOY_GUIDE.md` para tornar o acesso de deploy auditável.
- [ ] Restringir trust a `aud=sts.amazonaws.com` e `sub=repo:jeffesa/9ADJT-fase-5:environment:demo`; limitar a role a CloudFormation da stack `vaga-certa-sus-fase5-demo`, bucket/prefixo parametrizados e `iam:PassRole` somente para a role Lambda.
- [ ] Executar validação YAML/JSON, `mvn -B package -DskipTests`, `sam build` e `sam deploy --config-env demo` quando autorizado; confirmar outputs, tratamento de falha, ausência de `AWS_ACCESS_KEY_ID` estático e de wildcard amplo.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-023] Criar menu run.sh e comandos operacionais

📋 Descrição

Criar a entrada operacional inspirada na fase 4, adaptada ao único serviço e aos ciclos local/AWS, sem remoções silenciosas. Depender da TASK-022 e preparar a TASK-024.

✅ Critérios de Aceitação

- [ ] Criar `run.sh` e `docs/operation/RUN_COMMANDS.md` com detecção de Java 17, Maven, AWS CLI, SAM, curl e gh para oferecer uma entrada operacional única e verificável.
- [ ] Implementar menu e chamadas diretas `deps`, `build`, `tests`, `coverage`, `local-up`, `local-check`, `checks`, `sam-validate`, `package`, `deploy`, `smoke`, `scheduler-smoke`, `logs`, `rollback` e `destroy` no próprio `run.sh` para concentrar as operações aprovadas no serviço e validar a execução agendada.
- [ ] Executar `shellcheck run.sh`, `./run.sh help`, `./run.sh scheduler-smoke --help` e comandos não destrutivos; validar `sam deploy` somente com autorização e verificar que o deploy preserva o Scheduler global, retornando códigos e saídas verificáveis.
- [ ] Proteger rollback/destroy com confirmação, nome/conta/região/stack explícitos; não matar processos externos, remover stack sem confirmação ou aceitar stack fora do ambiente configurado.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-024] Executar smoke tests AWS pós-deploy

📋 Descrição

Verificar saúde, autorização, fluxo de negócio e execução do Scheduler global na stack AWS dedicada após o deploy, consumindo outputs reais e dados fictícios. Depender das TASK-023 e TASK-022 e preparar a TASK-025.

✅ Critérios de Aceitação

- [ ] Criar `scripts/smoke-test.sh`, `docs/deploy/POST_DEPLOY_SMOKE.md` e evidências sanitizadas `docs/evidence/aws-smoke/{run-1.json,run-2.json,summary.md}` para registrar a saúde da stack dedicada sem dados reais.
- [ ] Ler outputs CloudFormation e executar rotas de vaga, interesse, `offer-next`, recusa/expiração, reoferta, aceite, retry e métrica, e incluir chamadas não autenticadas e autenticadas.
- [ ] Validar o Scheduler global com expressão `rate(5 minutes)`, confirmar que a Lambda do `vaga-service` verifica ofertas expiradas e executa expiração/reoferta idempotente com paginação e limite por execução, sem criar Scheduler por vaga.
- [ ] Executar `STACK_NAME=... ./scripts/smoke-test.sh`, validar `401`, autorização, fluxo feliz, expiração/reoferta, correlação e ausência de dado real; registrar também a invocação do Scheduler e seus efeitos esperados.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-025] Documentar rollback, destroy protegido, release e Kanban

📋 Descrição

Fechar a operação segura de release, rollback, remoção e acompanhamento do Project 16. Depender da TASK-024 e preparar a TASK-026.

✅ Critérios de Aceitação

- [ ] Criar `docs/operation/RELEASE_CHECKLIST.md`, `ROLLBACK.md`, `KANBAN.md` e as referências usadas por `run.sh`, com gatilhos, pré-condições, comandos, evidências e responsáveis para tornar a operação acionável.
- [ ] Exigir confirmação de account/region/stack para rollback e destroy, registrar CloudFormation rollback e tornar o destroy protegido e acionável, removendo com segurança a stack e o Scheduler global sem deixar agendamentos órfãos.
- [ ] Registrar no Kanban `Status=To Do` para TASK-001/002 e `Backlog` para TASK-003..026; usar `P0` em 001..004, `P1` em 005..024 e `P2` em 025..026; usar somente `XS|S|M|L|XL` e os seis sprints definidos.
- [ ] Executar o checklist dry-run, `./run.sh rollback --help`, `./run.sh destroy --help` e `bash scripts/validate-kanban.sh`; fazer divergências retornarem código diferente de zero sem afetar outra fase ou stack não autorizada.

- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

### [TASK-026] Publicar README, documentação, operação e pacote PDF

📋 Descrição

Preparar a documentação, os vídeos, o diagrama e o pacote final de entrega do Vaga Certa SUS conforme as exigências do Hackathon. Depender das TASK-025 e TASK-001; concluir a release do MVP backend-first Vaga Certa SUS.

✅ Critérios de Aceitação

- [ ] Criar `README.md`, `docs/README.md`, `docs/API.md`, `docs/SECURITY.md`, OpenAPI, guias de deploy/monitoramento/operação, coleção de API e `docs/hackathon/VAGA-CERTA-SUS-HACKATHON.pdf` para permitir avaliação externa do MVP.
- [ ] Documentar comandos Maven/`run.sh`, `curl`, bearer/IAM, DynamoDB, CI/Sonar, SAM, `sam deploy`, Scheduler global `rate(5 minutes)`, Lambda do `vaga-service`, expiração/reoferta automática, paginação, limite por execução, idempotência, baixo custo como objetivo, CloudWatch, OIDC, smoke, logs, rollback e destroy seguro para permitir a execução sem consultar a conversa.
- [ ] Incluir no relatório a seção “Aprendizados e próximos passos”, com decisões técnicas, dificuldades, resultados e evoluções futuras, além dos sete capítulos sobre problema/hipótese/não escopo, fluxo/regras, arquitetura/desenvolvimento, API/segurança/dados, testes/qualidade, deploy/operação AWS e demonstração/evidências/limitações, com Java 17, Quarkus, Clean Architecture, vagas recuperadas, dados fictícios e ausência de impacto clínico validado.
- [ ] Criar no relatório um diagrama simples da arquitetura mostrando cliente/API, API Gateway, Lambda Quarkus, `vaga-service`, DynamoDB, CloudWatch e adapters opcionais de notificação.
- [ ] Criar o arquivo final `.txt` ou `.doc` exigido pela FIAP com link público do Drive; inserir no Drive o pitch, o vídeo do MVP, o relatório e os materiais complementares.
- [ ] Criar `VIDEO_SCRIPT.md` com dois vídeos de até oito minutos e `PUBLIC_LINKS.md` com URLs públicas sem permissão de edição; validar acesso anônimo ao Drive, cada URL sem credencial de edição e a reprodução dos vídeos para entregar referências acessíveis.
- [ ] Conferir no relatório resumo, problema, solução, processo, detalhes técnicos, arquitetura, links, aprendizados e próximos passos; conferir que relatório e pitch apresentem o diferencial do Vaga Certa SUS sem prometer resultados não medidos.
- [ ] Executar os comandos documentados, validar OpenAPI, testar o PDF com `pdftotext`, executar `git diff --check` e procurar secrets/dados reais; não prometer integração clínica, ML ou impacto não medido.
- [ ] Manter em inglês os nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas; manter em português o título, a descrição, os critérios da task e a documentação de planejamento.

## 4. Governança, issues e Project 16

Este arquivo é a fonte de verdade. Existem exatamente 26 issues ativas, uma para cada TASK-001 a TASK-026. A issue histórica fechada #18 permanece fechada, com seu histórico preservado e referência textual à TASK-013 canônica.

Mapeamento preservado: `#1→001`, `#2→002`, `#3→003`, `#4→004`, `#5→005`, `#6→006`, `#7→008`, `#8→009`, `#9→020`, `#10→010`, `#11→011`, `#12→012`, `#13→013`, `#14→016`, `#15→017`, `#16→021`, `#17→007`, `#19→019`, `#20→022`, `#21→023`, `#22→024`, `#23→026`, `#24→025`, `#25→014`, `#26→015`, `#27→018`. Dependências permanecem em texto no backlog e nos corpos, sem links rígidos.

Milestones: Sprint 1 — TASK-001–002; Sprint 2 — TASK-003–006; Sprint 3 — TASK-007–009; Sprint 4 — TASK-010–012; Sprint 5 — TASK-013–017; Sprint 6 — TASK-018–026. Labels combinam tipo técnico (`infra`, `feature`, `security`, `test`, `reliability`, `docs`), épico e `priority: high/medium/low`, sem um segundo identificador de task. O Project 16 usa somente os campos existentes: TASK-001/002 em `To Do`, posteriores em `Backlog`; `P0` para foundation/architecture/ports, `P1` para implementação, testes, qualidade, AWS e reliability, `P2` para release/documentação de apoio; tamanhos somente `XS|S|M|L|XL` conforme o trabalho.

## 5. Verificação e limite desta fase

Esta fase não executa Maven, SAM, AWS, deploy ou smoke real, porque os artefatos de implementação ainda não existem. Os comandos nas tasks são o contrato para a implementação posterior.

Após sincronizar backlog e issues, verificar:

```bash
git -C /Users/jefferson/Documents/FIAP/fase-5 diff --check
git -C /Users/jefferson/Documents/FIAP/fase-5 diff --name-only
gh issue list --repo jeffesa/9ADJT-fase-5 --state all --limit 100 --json number,title,state
gh project item-list 16 --owner jeffesa --format json
gh project field-list 16 --owner jeffesa --format json
gh repo view jeffesa/9ADJT-fase-5 --json isPrivate,description,defaultBranchRef
for p in /Users/jefferson/Documents/FIAP/fase-1 /Users/jefferson/Documents/FIAP/fase-2 /Users/jefferson/Documents/FIAP/fase-3 /Users/jefferson/Documents/FIAP/fase-4; do git -C "$p" status --short --branch; done
```

O commit e o push desta tarefa devem conter somente `docs/planejamento/BACKLOG.md`. `.agents`, credenciais, exports de issues e qualquer alteração pré-existente não entram no stage. Não executar nova rodada de revisão sem confirmação do usuário.
