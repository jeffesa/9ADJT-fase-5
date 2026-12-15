# BACKLOG — Vaga Certa SUS | Fase 5

> Backlog executável do MVP backend-first do Hackaton-9ADJT. Este arquivo é a fonte única para implementação futura, documentação e sincronização do GitHub Project.
>
> **Estado desta fase:** somente planejamento e sincronização documental. Não criar agora código, `pom.xml`, `run.sh`, workflow, template SAM, segredo, recurso AWS ou deploy. A implementação futura será um único serviço `vaga-service` em Java 17/Quarkus 3.8.4, com deploy AWS obrigatório em ambiente de demonstração.
>
> **Repositório:** `jeffesa/9ADJT-fase-5` permanece público, com descrição adequada ao Vaga Certa SUS. O GitHub Project 16 permanece privado e usa Kanban. Dependências abaixo são texto deliberado, para tolerar mudanças de desenvolvimento sem transformar a especificação em uma lista rígida de versões.

## 1. Direção do produto

### Problema e hipótese

O Vaga Certa SUS recupera uma vaga de atendimento já liberada por cancelamento, reagendamento ou ausência esperada. O operador registra a vaga, e pacientes que declararam previamente quando conseguem comparecer podem receber uma oferta específica. O sistema cruza somente unidade, serviço e horário; não cria agenda genérica e não decide prioridade clínica.

A hipótese é: se uma unidade registrar uma vaga realmente liberada e puder cruzá-la com disponibilidades declaradas, parte dos horários que seriam perdidos poderá ser recuperada com menos contato manual e justificativa operacional para cada oferta. A demonstração usa dados fictícios. O impacto será medido por vagas recuperadas, sem afirmar resultado populacional não validado.

### Atores e fluxo

- **Paciente:** declara e retira disponibilidade, consulta as próprias ofertas e aceita ou recusa uma oferta dentro do prazo.
- **Operador da unidade:** registra a vaga liberada, inicia a próxima oferta da própria unidade, acompanha o resultado, reprocessa notificação pendente e consulta a métrica autorizada.
- **Componentes técnicos:** API Gateway, Lambda, Quarkus, DynamoDB, CloudWatch e IAM não são personas nem entidades de negócio.

O fluxo é explícito: registrar vaga; declarar disponibilidade; operador chamar `offer-next`; selecionar o primeiro compatível por `enteredAt`; criar oferta com `expiresAt`; publicar `OFFER_CREATED`; notificar; aceitar, recusar ou expirar; reofertar sem repetir paciente/interesse; registrar `recoveredAt` após aceite válido.

### Escopo autorizado

Inclui vaga liberada, disponibilidade de uma a cinco janelas, compatibilidade explicável por unidade/serviço/intervalo, ordem de espera por `enteredAt`, uma oferta pendente por vaga, expiração, aceite, recusa, reoferta controlada, evento `OFFER_CREATED`, adapter demonstrativo de e-mail, métrica de vagas recuperadas, bearer token de demonstração, dados fictícios, API backend-first e deploy AWS demonstrável.

Ficam fora: frontend e aplicativo; triagem, diagnóstico, urgência, recomendação médica ou prioridade clínica; prontuário, sintomas, CPF, cartão SUS e demais dados clínicos; geolocalização, rotas e transporte; machine learning, pontuação opaca e otimização complexa; integração nacional, regulação ou agenda oficial; múltiplos canais; catálogo nacional; CRUD de consultas; scheduler recorrente; EventBridge, SQS, RabbitMQ, GraphQL, broker adicional ou múltiplas bases; endpoint de seed/reset; relatórios analíticos avançados; gestão financeira. Os módulos `receive-feedback`, `send-notification`, `generate-report` e `local-http` da fase 4 não serão copiados. SNS e SES são condicionais e nunca pré-requisitos do deploy principal.

### Regras de produto que não podem ser perdidas

- `patientId`, `actorId` e `unitId` do operador vêm do principal autenticado, nunca do corpo.
- Timestamps são `Instant` UTC e usam `Clock` injetável. Aceite só vale quando `now < expiresAt`; `now == expiresAt` materializa `EXPIRED`.
- `LiberatedSlot`: `AVAILABLE → OFFERED → RECOVERED`, ou `OFFERED → AVAILABLE` em recusa/expiração.
- `WaitingInterest`: `WAITING → OFFERED → FULFILLED`, ou retorno a `WAITING`; retirada durante oferta responde `409 INTEREST_IN_OFFER`.
- `SlotOffer`: `PENDING → ACCEPTED`, `DECLINED` ou `EXPIRED`; oferta encerrada nunca é reaberta.
- O candidato é o primeiro compatível em `enteredAt`, com desempate por `interestId`; uma tentativa não repete paciente nem interesse para a mesma vaga.
- Evento e notificação têm estados separados, idempotência por `eventId` e entrega ao menos uma vez explicitamente documentada.
- A métrica é derivada: `vagasLiberadas`, `vagasRecuperadas` e taxa nula quando não houver denominador, com paginação de evidências.

## 2. Arquitetura e entrega futura

A implementação terá um único módulo de negócio `vaga-service`, Java 17, Maven e Quarkus 3.8.4, em Clean Architecture (`infra → application → domain`). O domínio não terá anotações de framework. O caminho AWS principal é API Gateway → Lambda Quarkus → DynamoDB, com CloudWatch e IAM de menor privilégio. A referência operacional é a fase 4: Maven/JaCoCo/Sonar Quality Gate, SAM, OIDC, logs, métricas, alarmes, smoke, rollback, remoção protegida e menu `run.sh`, adaptados ao único serviço desta fase.

A árvore futura mínima é:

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
docs/api-collection/
```

A raiz terá um `pom.xml` pai e exatamente o filho `vaga-service`. Os comandos futuros de build/teste são `mvn -B clean verify`; empacotamento é `mvn -B package -DskipTests`, seguido de `sam build`; validação é `sam validate --lint`. O deploy ocorre apenas após autorização explícita, em stack dedicada de demonstração. Esta fase não executa nenhum desses comandos.

## 3. Inventário ordenado e dependências

Cada tarefa abaixo é independente de decisões não registradas. Os campos **Objetivo**, **Contexto**, **Escopo**, **Artefatos**, **Comandos/verificação**, **Aceitação**, **Dependências**, **Definition of Done** e **Desbloqueia** são obrigatórios para a execução.

### TASK-001 Product foundation

- **Objetivo:** produzir a seção de produto, problema, atores, hipótese, impacto e limites do Vaga Certa SUS neste backlog e identificar as saídas posteriores de produto/documentação.
- **Contexto:** o MVP recupera vaga liberada, não oferece agenda genérica. A fonte funcional é o PDF da fase e as decisões registradas neste documento.
- **Escopo:** consolidar backend-first, responsabilidades de paciente/operador, métrica de vaga recuperada, escopo e não escopo. Não implementar código, frontend ou integração externa.
- **Artefatos:** `docs/planejamento/BACKLOG.md`, incluindo seções 1 e 2 e referências aos futuros `docs/README.md`, `docs/API.md`, `docs/SECURITY.md` e pacote do hackathon.
- **Comandos/verificação:** revisar `docs/Hackaton-9ADJT.pdf`; conferir no backlog o nome oficial, backend-only MVP, atores, hipótese, impacto e exclusões; executar `git diff --check` após a edição.
- **Aceitação:** um programador entende o problema e o primeiro fluxo sem consultar a conversa; nenhuma afirmação promete impacto não medido; o PDF e o não escopo estão refletidos.
- **Dependências:** nenhuma.
- **Definition of Done:** produto, personas, hipótese, escopo, não escopo e saídas futuras estão escritos e revisados.
- **Desbloqueia:** TASK-002.

### TASK-002 Contracts and rules

- **Objetivo:** especificar contratos HTTP, envelope de erro, autenticação, estados, expiração, evento, notificação, persistência e métrica antes do código.
- **Contexto:** handlers e adapters precisam de uma fonte testável para não mover regra de negócio para a borda.
- **Escopo:** documentar ator, request, sucesso, erros, status, `Clock`/UTC, campos derivados do principal, cursor, limite de candidatos 100, semântica DynamoDB, `OFFER_CREATED`, `eventStatus` e `notificationStatus`.
- **Artefatos:** `docs/API.md`, `docs/contracts/openapi.yaml` e `docs/contracts/events.md`, ou caminhos equivalentes explicitamente escolhidos e referenciados.
- **Comandos/verificação:** validar YAML/OpenAPI com ferramenta escolhida; revisar cada endpoint para ator, request, sucesso, erros e status; testar exemplos de expiração, cursor e payload sem dados clínicos/tokens.
- **Aceitação:** todos os endpoints têm contrato completo; `patientId`/`unitId` derivados não entram no corpo; `now == expiresAt` expira; evento e notificação são estados separados; métricas têm intervalo UTC e paginação.
- **Dependências:** TASK-001.
- **Definition of Done:** contratos versionados, exemplos seguros e regras de transição revisadas.
- **Desbloqueia:** TASK-003.

### TASK-003 Quarkus foundation

- **Objetivo:** criar a fundação técnica futura com Java 17, Quarkus 3.8.4 e um único módulo `vaga-service`.
- **Contexto:** a fase 4 centraliza versões Maven, compilador, Surefire, JaCoCo e Sonar e executa `mvn -B clean verify`.
- **Escopo:** criar `pom.xml` raiz, `vaga-service/pom.xml`, perfis `test/dev/demo`, `application.properties`, `.gitignore`, wrapper Maven opcional e a árvore Java/teste indicada. Não colocar `run.sh`, SAM ou deploy nesta tarefa.
- **Artefatos:** `pom.xml`, `vaga-service/pom.xml`, `vaga-service/src/main/java/com/fiap/vagacerta/{domain,application,infra}`, `vaga-service/src/test/java/com/fiap/vagacerta/{domain,application,infra}`, `vaga-service/src/main/resources/application.properties`, `.gitignore` e wrapper opcional.
- **Comandos/verificação:** com JDK 17, `mvn -B clean verify`; conferir a árvore e que o build não usa AWS.
- **Aceitação:** um módulo Quarkus 3.8.4 compila em Java 17; perfis carregam; não existem módulos da fase 4 nem infraestrutura nesta tarefa.
- **Dependências:** TASK-002.
- **Definition of Done:** POMs e árvore mínima compilam, testes-base passam e artefatos de build são ignorados.
- **Desbloqueia:** TASK-004.

### TASK-004 Clean Architecture and ports

- **Objetivo:** definir direção de dependências, composição e portas do caso de uso.
- **Contexto:** o domínio deve permanecer framework-free e os handlers não podem conter matching ou transações.
- **Escopo:** criar interfaces para slots, interesses, ofertas, operações atômicas, `Clock`, `EventPublisher`, `NotificationSender` e autenticação; criar `Principal` interno.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/domain`, `.../application`, `.../infra`, composição root e teste ArchUnit ou equivalente.
- **Comandos/verificação:** executar teste de direção de dependência e `mvn -B clean verify`; inspecionar que `domain` não importa Quarkus/AWS.
- **Aceitação:** somente `infra` depende de `application`, e `application` de `domain`; portas têm contratos explícitos; principal não expõe token ao domínio.
- **Dependências:** TASK-003.
- **Definition of Done:** estrutura e teste arquitetural passam sem exceções não justificadas.
- **Desbloqueia:** TASK-005.

### TASK-005 Domain model

- **Objetivo:** implementar entidades, valores, enums, validações e transições legais sem framework.
- **Contexto:** `LiberatedSlot`, `WaitingInterest` e `SlotOffer` carregam as regras de recuperação e expiração.
- **Escopo:** implementar janelas `[start,end)`, códigos, status, critérios de seleção, `Instant` UTC, `Clock` injetável e rejeição de transições ilegais.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/domain/{slot,interest,offer,shared}` e testes correspondentes.
- **Comandos/verificação:** executar testes unitários de campos válidos/inválidos, `now < expiresAt`, igualdade na fronteira e todas as transições.
- **Aceitação:** domínio não conhece HTTP/AWS; invariantes de datas, quantidade/duração de janelas e estados são verificáveis; oferta encerrada não reabre.
- **Dependências:** TASK-004.
- **Definition of Done:** entidades imutáveis ou controladamente mutáveis, validações cobertas e transições documentadas.
- **Desbloqueia:** TASK-006.

### TASK-006 Application and in-memory MVP

- **Objetivo:** implementar casos de uso e fakes para demonstrar o fluxo inteiro sem AWS.
- **Contexto:** o fake é a referência funcional antes da persistência física.
- **Escopo:** criar vaga/interesse; `offer-next`; compatibilidade e ordem `enteredAt`; duplicidade; aceitar/recusar; expiração direta; reoferta sem repetição; retirada; limite de candidatos; métricas paginadas e idempotência.
- **Artefatos:** `vaga-service/src/main/java/.../application`, `.../infra/fake` e testes de casos de uso.
- **Comandos/verificação:** `mvn -B clean verify`; testes com `Clock` determinístico, oferta chamada exatamente em `expiresAt`, aceite atômico, no-op idempotente e totais paginados.
- **Aceitação:** regras funcionam sem HTTP e sem AWS; concorrência não aceita duas vezes; `CANDIDATE_LIMIT_REACHED` respeita 100 referências lidas.
- **Dependências:** TASK-005.
- **Definition of Done:** casos de uso e fakes reproduzem todos os cenários da seção 1 e têm testes determinísticos.
- **Desbloqueia:** TASK-007.

### TASK-007 Local HTTP API

- **Objetivo:** expor as rotas `/v1` sobre adapters em memória.
- **Contexto:** a demonstração local precisa ser executável por curl/Postman/Swagger antes do DynamoDB.
- **Escopo:** handlers/resources, DTOs, mappers, `X-Request-Id`, envelope de erro e OpenAPI; handlers só convertem entrada, autenticação e resposta.
- **Artefatos:** `vaga-service/src/main/java/com/fiap/vagacerta/infra/http`, recursos OpenAPI ou `docs/API.md`, e testes HTTP.
- **Comandos/verificação:** executar testes Quarkus HTTP e o roteiro curl de sucesso/erro para toda rota.
- **Aceitação:** cada rota do contrato funciona localmente; nenhuma lógica de matching está no handler; todos os erros têm envelope e `X-Request-Id`.
- **Dependências:** TASK-006.
- **Definition of Done:** API local completa sobre memória, documentação publicada e suíte HTTP verde.
- **Desbloqueia:** TASK-008.

### TASK-008 Security

- **Objetivo:** proteger a API com bearer token configurável e autorização por ator, paciente e unidade.
- **Contexto:** tokens são configuração de demonstração, não código nem dado de domínio.
- **Escopo:** resolver principal, autenticação, ownership, ordem `401`/`403`/`404`/`409`, redaction de resposta/log e testes.
- **Artefatos:** `vaga-service/src/main/java/.../infra/security`, limites de autorização na aplicação e configuração local segura.
- **Comandos/verificação:** testar token ausente/inválido, ator errado, outro paciente e outra unidade; executar `mvn -B clean verify`.
- **Aceitação:** campos derivados não podem ser falsificados; respostas e logs não expõem token, e-mail completo ou dado clínico.
- **Dependências:** TASK-007.
- **Definition of Done:** autenticação e autorização cobertas por testes e documentadas.
- **Desbloqueia:** TASK-009.

### TASK-009 Fixtures and repeatable local data

- **Objetivo:** preparar cenário local fictício, repetível e seguro.
- **Contexto:** a demonstração não pode depender de seed/reset exposto nem de dados pessoais reais.
- **Escopo:** configuração não versionada de principais `example.org`, exemplos versionados, script curl/Postman, expiração curta, falhas controláveis e instruções de reinício.
- **Artefatos:** `docs/demo`, `docs/api-collection`, exemplo de configuração segura e script de preparação.
- **Comandos/verificação:** executar o cenário roteirizado duas vezes após reiniciar o processo e comparar comportamento; verificar que não há endpoint seed/reset.
- **Aceitação:** valores são fictícios; repetição tem resultado determinístico; segredo não é versionado; reset é somente reinício local.
- **Dependências:** TASK-008.
- **Definition of Done:** fixture, coleção e roteiro documentados com evidência segura.
- **Desbloqueia:** TASK-010.

### TASK-010 Event contract and local publication

- **Objetivo:** persistir e publicar `OFFER_CREATED` com ordem e payload seguros.
- **Contexto:** o evento nasce depois da oferta persistida e usa um `eventId` único.
- **Escopo:** publisher/consumer local, payload sem clínica/token/e-mail completo, `eventStatus`, duas tentativas de falha e retry do mesmo evento.
- **Artefatos:** portas de evento em `application`, adapters em `infra/messaging` e `docs/contracts/events.md`.
- **Comandos/verificação:** testar serialização, persistência antes da publicação, falha em duas tentativas e retry com o mesmo `eventId`.
- **Aceitação:** não há publicação antes da oferta; reentrega não duplica; `eventStatus` não sobrescreve `notificationStatus`.
- **Dependências:** TASK-009.
- **Definition of Done:** evento local idempotente, payload revisado e testes de falha verdes.
- **Desbloqueia:** TASK-011.

### TASK-011 Notification adapter

- **Objetivo:** implementar o adapter demonstrativo de e-mail/mensagem a partir do evento local.
- **Contexto:** a notificação é posterior à publicação e não pode bloquear o núcleo por ausência de SES/SNS.
- **Escopo:** `NotificationSender`, conteúdo seguro, deduplicação por `eventId`, falha temporária/permanente e adapters SES/SNS apenas condicionais.
- **Artefatos:** `vaga-service/src/main/java/.../infra/messaging`, configuração condicional e documentação do canal.
- **Comandos/verificação:** testar que notificação começa somente após `PUBLISHED`, que não lê DynamoDB sem necessidade e que falhas são classificadas.
- **Aceitação:** adapter demonstrativo funciona sem AWS; SES/SNS não são dependência de build/deploy; mensagem não contém dado clínico.
- **Dependências:** TASK-010.
- **Definition of Done:** sender e adapters condicionais têm testes e limites documentados.
- **Desbloqueia:** TASK-012.

### TASK-012 Retry and idempotency

- **Objetivo:** retomar publicação/notificação do primeiro estágio incompleto com limites e estados separados.
- **Contexto:** o MVP assume entrega ao menos uma vez e precisa tornar a limitação operacional explícita.
- **Escopo:** retry máximo de duas tentativas por estágio, `FAILED`, `RETRY_REQUIRED`, `OFFER_NOT_PENDING`, `NOTIFICATION_NOT_RETRYABLE`, chamadas concorrentes e no-op concluído.
- **Artefatos:** casos de uso de retry, atualizações condicionais, logs seguros e `docs/contracts/events.md`.
- **Comandos/verificação:** testar evento/notificação duplicados, falha temporária/permanente, oferta encerrada, retry concorrente e retry já concluído.
- **Aceitação:** estágio concluído nunca é repetido; oferta permanece válida em falha; a limitação entre envio e gravação de `SENT` está documentada.
- **Dependências:** TASK-011.
- **Definition of Done:** matriz de estados e testes de idempotência passam.
- **Desbloqueia:** TASK-013.

### TASK-013 DynamoDB persistence

- **Objetivo:** trocar o fake por persistência DynamoDB sem alterar o comportamento funcional.
- **Contexto:** a disponibilidade é declarada antes da vaga e exige projeção por data; a Query precisa preservar `enteredAt`.
- **Escopo:** registros canônicos, projeção `AVAIL#{unitId}#{serviceCode}#{yyyy-MM-dd}`, bloqueio de duplicidade, GSI/query, transações/condições, limite 100, métricas paginadas e mapeamentos.
- **Artefatos:** `vaga-service/src/main/java/.../infra/persistence`, suporte de persistência do futuro `infra/template.yaml` e testes de contrato.
- **Comandos/verificação:** testar mapper, transações, limpeza de projeção, corrida de expiração/aceite e equivalência fake/Dynamo; confirmar Query sem Scan na rota principal.
- **Aceitação:** criação/retirada/aceite usam condições/transações; Query lê no máximo 100 referências por tentativa; nenhuma tabela de outros serviços é criada.
- **Dependências:** TASK-012 e TASK-006.
- **Definition of Done:** adapter, projeção, índices e testes reproduzem o fake e impedem duplicidade/race.
- **Desbloqueia:** TASK-014.

### TASK-014 Local and application tests

- **Objetivo:** consolidar a suíte sem credenciais AWS.
- **Contexto:** domínio, aplicação, persistência, eventos e autorização precisam de testes independentes do ambiente.
- **Escopo:** JUnit 5, Mockito/fakes, contratos de persistência, concorrência, métricas, eventos/notificação e autorização.
- **Artefatos:** `vaga-service/src/test/java` e recursos de teste.
- **Comandos/verificação:** `mvn -B clean verify`; verificar relatório JaCoCo XML/HTML e registrar cobertura sem excluir código de negócio silenciosamente.
- **Aceitação:** suíte reproduz regras e erros objetivos, não usa credenciais; JaCoCo é gerado para pai/módulo conforme configuração.
- **Dependências:** TASK-013.
- **Definition of Done:** testes verdes, cobertura publicada e lacunas explicitamente registradas.
- **Desbloqueia:** TASK-015.

### TASK-015 API, security and contract tests

- **Objetivo:** validar por HTTP o contrato completo e as fronteiras de segurança.
- **Contexto:** testes unitários não comprovam serialização, status e redaction reais.
- **Escopo:** Quarkus HTTP para todas as rotas, OpenAPI/erro/evento, validação, principal derivado, idempotência, cursor, limite, fronteira de expiração e redaction.
- **Artefatos:** testes em `vaga-service/src/test/java/.../infra/http` e fixtures de contrato.
- **Comandos/verificação:** executar suíte HTTP/curl completa e `mvn -B clean verify`.
- **Aceitação:** sucesso e falha têm status/envelope corretos; `401`/`403` obedecem a ordem; nenhum retorno é `501`.
- **Dependências:** TASK-014.
- **Definition of Done:** contrato, segurança e serialização aprovados em testes automatizados.
- **Desbloqueia:** TASK-016.

### TASK-016 Local smoke/demo

- **Objetivo:** executar o cenário end-to-end fictício antes da AWS.
- **Contexto:** a prova backend-first deve ser reprodutível e demonstrar a hipótese sem frontend.
- **Escopo:** criar vaga; disponibilidades compatível/incompatível; oferta; recusa/expiração; reoferta; aceite; retry; métrica; `401` e `403`; reinício.
- **Artefatos:** script/roteiro local em `scripts` ou `docs/demo`, evidência segura e comandos exatos.
- **Comandos/verificação:** iniciar aplicação conforme documentação, executar o cenário completo duas vezes e verificar reinicialização e ausência de `501`.
- **Aceitação:** oferta é explicável, expirada no limite, reoferta não repete, aceite recupera a vaga e métrica conta uma vez.
- **Dependências:** TASK-015.
- **Definition of Done:** smoke local reproduzível, sem dados reais, com evidência versionável segura.
- **Desbloqueia:** TASK-017.

### TASK-017 SAM infrastructure

- **Objetivo:** definir a infraestrutura mínima de um único serviço Quarkus Lambda.
- **Contexto:** AWS é caminho obrigatório após a demonstração local, mas esta tarefa não cria os módulos da fase 4.
- **Escopo:** API Gateway, uma Lambda, DynamoDB dedicada, IAM de menor privilégio, parâmetros, outputs e nomes seguros.
- **Artefatos:** `infra/template.yaml` e `infra/samconfig.toml`.
- **Comandos/verificação:** `mvn -B package -DskipTests`; `sam build`; `sam validate --lint`; conferir que não há `receive-feedback`, `send-notification`, `generate-report`, `local-http`, EventBridge, SQS, RabbitMQ, GraphQL ou segundo serviço.
- **Aceitação:** template valida e empacota; permissões são mínimas; SNS/SES são opcionais; tabela é dedicada e parametrizada.
- **Dependências:** TASK-016 e TASK-014.
- **Definition of Done:** SAM reproduz o serviço e os outputs necessários sem deploy nesta tarefa.
- **Desbloqueia:** TASK-018.

### TASK-018 Observability and operational telemetry

- **Objetivo:** tornar operação e troubleshooting observáveis sem vazar dados.
- **Contexto:** a profundidade operacional da fase 4 inclui CloudWatch, retenção, métricas, alarmes e guia de interpretação.
- **Escopo:** log groups/retention, request/event/offer IDs, métricas úteis de Lambda/API/oferta, alarmes justificados, redaction e limitações.
- **Artefatos:** `docs/qualidade/MONITORING_GUIDE.md`, recursos de log/métrica no template e instrumentação do serviço.
- **Comandos/verificação:** revisar logs sem token, e-mail completo ou clínica; validar no template retenção e recursos de métrica; executar testes de logging.
- **Aceitação:** cada ocorrência pode ser correlacionada sem segredo; alarmes têm limiar/interpretação; limitações de métricas e entrega ao menos uma vez estão escritas.
- **Dependências:** TASK-017.
- **Definition of Done:** guia, redaction, retenção e métricas testados e prontos para operação.
- **Desbloqueia:** TASK-019.

### TASK-019 CI, JaCoCo, Sonar and Quality Gate

- **Objetivo:** automatizar qualidade e publicação de evidências sem deploy no job de validação.
- **Contexto:** a fase 4 usa Maven, JaCoCo XML/HTML, Sonar e Quality Gate bloqueante, com Java 17 e cache.
- **Escopo:** workflow(s), branches/PRs necessários, `sonar-project.properties`, cobertura pai/módulo, cache Maven, análise Sonar, espera do Quality Gate, artefatos e configuração somente por secrets.
- **Artefatos:** `.github/workflows/ci-cd.yml` ou workflows separados, `sonar-project.properties` e configuração Maven de JaCoCo.
- **Comandos/verificação:** `mvn -B clean verify`; validar workflow e execução; confirmar que CI não usa chaves AWS estáticas e não faz deploy.
- **Aceitação:** build Java 17, testes, cobertura e Sonar são executados; Quality Gate falho bloqueia; secrets não aparecem em texto.
- **Dependências:** TASK-018 e TASK-014.
- **Definition of Done:** pipeline de qualidade verde com evidências e gate bloqueante.
- **Desbloqueia:** TASK-020.

### TASK-020 CD and mandatory AWS deploy

- **Objetivo:** publicar o serviço em stack dedicada de demonstração com caminho controlado.
- **Contexto:** deploy é requisito do projeto, mas SNS/SES não podem bloquear o núcleo.
- **Escopo:** job de deploy com GitHub Environment, `id-token: write`, OIDC, subject explícito na trust policy, `mvn package`, `sam build`, `sam deploy`, parâmetros, outputs, concorrência e falha tratada.
- **Artefatos:** job/workflow de deploy, trust policy documentada, `docs/deploy/AWS_DEPLOY_GUIDE.md` e configuração SAM.
- **Comandos/verificação:** seguir caminho documentado em ambiente autorizado; conferir outputs e rollback; não usar credenciais estáticas nem produção.
- **Aceitação:** somente branch/ambiente autorizado publica; OIDC e menor privilégio estão configurados; falha impede falsa conclusão; stack é dedicada.
- **Dependências:** TASK-019 e TASK-017.
- **Definition of Done:** deploy demonstrável, reproduzível e auditável com rollback documentado.
- **Desbloqueia:** TASK-021.

### TASK-021 run.sh operational menu

- **Objetivo:** implementar menu colorido inspirado na fase 4 e comandos diretos para todo o ciclo.
- **Contexto:** o operador precisa de uma entrada consistente para dependências, build, teste, local, SAM e AWS.
- **Escopo:** `deps`, `build`, `tests`, `coverage`, `local-up`, `local-check`, `checks`, `sam-validate`, `package`, `deploy`, `smoke`, `logs`, `rollback` e `remove` protegido. Detectar JDK 17, Maven, AWS CLI, SAM, curl e gh quando aplicável; nunca matar processos não pertencentes ao projeto.
- **Artefatos:** `run.sh`, atualizações no `README.md` e scripts auxiliares justificados.
- **Comandos/verificação:** `./run.sh help`; executar cada comando não destrutivo; testar recusa de remove/rollback sem confirmação explícita e escopo de stack.
- **Aceitação:** menu interativo e comandos diretos funcionam; deploy exige autorização; remoção nunca é silenciosa nem atinge stack fora do escopo.
- **Dependências:** TASK-020.
- **Definition of Done:** menu, detecção, proteção e documentação passam em ambiente limpo.
- **Desbloqueia:** TASK-022.

### TASK-022 AWS smoke tests and evidence

- **Objetivo:** verificar o endpoint API Gateway e o fluxo de negócio em uma stack dedicada.
- **Contexto:** smoke AWS deve consumir outputs e falhar em status inesperado, sem produção ou dados pessoais.
- **Escopo:** chamadas não autenticadas/autenticadas, fluxo de vaga/interesse/oferta/aceite, métricas, captura de build/testes e diagnóstico de stack.
- **Artefatos:** `scripts/smoke-test.sh` ou equivalente e instruções em `docs/deploy/AWS_DEPLOY_GUIDE.md`.
- **Comandos/verificação:** executar com outputs da stack dedicada; validar códigos esperados, falhar em qualquer código inesperado e guardar somente evidência segura.
- **Aceitação:** smoke cobre comportamento e segurança; não depende de SNS/SES; não usa produção ou dados reais; rollback fica acionável após falha.
- **Dependências:** TASK-021 e TASK-020.
- **Definition of Done:** smoke AWS repetível, com entradas/saídas e evidências documentadas.
- **Desbloqueia:** TASK-023.

### TASK-023 Documentation and hackathon artifacts

- **Objetivo:** produzir o pacote público necessário para uso, avaliação e apresentação.
- **Contexto:** o PDF exige documentação, relatório, pitch e vídeos além do código executável.
- **Escopo:** README raiz, índice docs, API, segurança, deploy, monitoramento, guia local/demo, coleção, relatório, pitch/MVP runbooks e pacote de link público read-only em `.txt`/link do Drive.
- **Artefatos:** `README.md`, `docs/README.md`, `docs/API.md`, `docs/SECURITY.md`, `docs/deploy/AWS_DEPLOY_GUIDE.md`, `docs/qualidade/MONITORING_GUIDE.md`, `docs/operation/`, `docs/api-collection/` e arquivo de links exigido pelo PDF.
- **Comandos/verificação:** conferir os sete capítulos do relatório, dois vídeos de até 8 minutos, links públicos read-only, instruções de API/deploy/run.sh/rollback, SNS/SES condicional e não escopo.
- **Aceitação:** uma pessoa externa consegue rodar a demonstração e entender limitações; nenhuma documentação promete integração, clínica, ML ou impacto não comprovado.
- **Dependências:** TASK-022 e TASK-001.
- **Definition of Done:** pacote completo, links testados e artefatos sem segredo/dado real.
- **Desbloqueia:** TASK-024.

### TASK-024 Operations and Kanban/release readiness

- **Objetivo:** fechar governança, operação e auditoria independente do MVP.
- **Contexto:** o produto precisa sobreviver à passagem de desenvolvimento para publicação controlada.
- **Escopo:** política de branch/PR/commit; transições do Project; labels; milestones; mapa de prioridade/tamanho; checklist de release; evidência de build/deploy; CloudWatch/logs; rollback/remoção; auditoria final.
- **Artefatos:** `docs/operation/RELEASE_CHECKLIST.md`, `docs/operation/ROLLBACK.md`, `docs/operation/KANBAN.md` e documentação equivalente de labels/milestones.
- **Comandos/verificação:** confirmar Project 16 privado, repositório público com descrição adequada, issues e itens sincronizados, mudanças autorizadas publicadas e `git status` das fases 1–4 inalterado.
- **Aceitação:** fluxo Kanban é operacional; prioridade P0/P1/P2, tamanho S/M/L/XL, status, labels e milestones correspondem às tarefas; rollback/remove são protegidos; auditoria não encontra recurso fora do escopo.
- **Dependências:** TASK-023.
- **Definition of Done:** checklist aprovado, Project sincronizado e evidências finais armazenadas sem segredo.
- **Desbloqueia:** release do MVP backend-first Vaga Certa SUS.

## 4. Governança do backlog e sincronização GitHub

A fonte de verdade é este arquivo. Reutilizar as issues existentes para TASK-001..TASK-020 sempre que possível, atualizar título, corpo, labels e milestone, e criar somente TASK-021..TASK-024. Não criar uma segunda TASK-013. A issue histórica fechada **#18** permanece fechada e não é apagada nem reaberta; deve receber o contexto de duplicata se o label existir e um comentário apontando para a TASK-013 obrigatória sobrevivente.

O Project 16 é Kanban privado. Todos os 24 itens ativos devem estar no projeto. TASK-001 e TASK-002 começam em **To Do**; tarefas posteriores ficam em **Backlog** enquanto não estiverem realmente concluídas. Prioridade é P0 para fundação/produto/contrato e caminho crítico, P1 para implementação/qualidade/infraestrutura, P2 para documentação/operação de apoio. Tamanho usa S/M/L/XL conforme esforço e integração. Labels devem representar tipo (`planning`, `feature`, `infra`, `security`, `test`, `docs`, `reliability`), prioridade, épico (`produto`, `fundação`, `domínio`, `api`, `evento`, `qualidade`, `aws`) e o conceito Kanban quando já existir.

A descrição do repositório deve comunicar que `jeffesa/9ADJT-fase-5` é o backend-first Vaga Certa SUS para recuperar vagas liberadas com disponibilidade declarada, compatibilidade explicável e oferta expiráveis, com Java/Quarkus/AWS planejados. A visibilidade do repositório continua pública; a do Project continua privada; `develop` é a branch de publicação.

## 5. Verificação desta fase, sem implementação

Executar somente depois da sincronização documental/GitHub e registrar evidência:

```bash
cd /Users/jefferson/Documents/FIAP/fase-5
git diff --check
git status --short --branch
git diff --name-only
gh issue list --repo jeffesa/9ADJT-fase-5 --state all --limit 100
gh project item-list 16 --owner jeffesa --format json
gh repo view jeffesa/9ADJT-fase-5 --json isPrivate,description,defaultBranchRef
gh project view 16 --owner jeffesa --format json
for p in /Users/jefferson/Documents/FIAP/fase-1 /Users/jefferson/Documents/FIAP/fase-2 /Users/jefferson/Documents/FIAP/fase-3 /Users/jefferson/Documents/FIAP/fase-4; do git -C "$p" status --short --branch; done
```

A verificação deve confirmar uma issue ativa por TASK-001..TASK-024, issue #18 fechada como histórico, títulos/corpos/labels/milestones sincronizados, prioridade/tamanho/status do Project, repositório público, Project privado e branch `develop`. `git diff --name-only` e o commit devem conter somente `docs/planejamento/BACKLOG.md`; `.agents` e credenciais nunca entram no commit.

Não executar Maven, SAM, AWS, deploy ou smoke real nesta fase: ainda não existem `pom.xml`, fonte, `run.sh`, workflow ou template, e criá-los/implantá-los é explicitamente fora do escopo. Os comandos futuros estão registrados nas tarefas para a implementação posterior.
