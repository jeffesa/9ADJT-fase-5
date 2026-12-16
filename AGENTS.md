# Instruções para agentes do repositório

## Escopo

Este repositório contém o planejamento da fase 5 do projeto Vaga Certa SUS. Agentes devem trabalhar somente no escopo solicitado, preservar as 26 tasks e evitar alterações em fases anteriores, no Project 16 e no Kanban quando a task não pedir isso.

A fonte local do backlog é `docs/planning/BACKLOG.md`. Preserve títulos, descrições, prioridades, milestones, dependências, ordem e conceito das tasks. Não crie código de aplicação, infraestrutura, secrets, deploy ou workflows sem solicitação explícita.

## Regra global de idioma técnico

Tasks, subtasks, títulos de issues, descrições, critérios de aceitação e documentação de planejamento devem ser escritos em português, como definido para a fase 5. Português também pode ser usado no pitch, no relatório, na documentação de entrega e nos textos exibidos a usuários brasileiros quando o projeto exigir.

Código e identificadores técnicos devem permanecer em inglês. Isso inclui nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints HTTP, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas.

Um identificador técnico é interpretado, chamado, armazenado, testado ou publicado por um sistema. Exemplos: `SlotOffer`, `POST /v1/slots`, `patientId`, `OFFER_CREATED`, `AVAILABLE`, `VagaCertaTable`, `EntityStateIndex` e `AWS_REGION`. A prosa em português pode explicar esses identificadores, mas não deve traduzi-los nem criar variantes.

## Fluxo de trabalho dos agentes

Antes de alterar arquivos, leia a task aplicável e as convenções existentes. Faça a menor mudança que atenda à task. Mantenha exports temporários de issues fora do repositório. Nunca inclua alterações sem relação com a task em um commit.

Antes de concluir uma task, verifique:

- [ ] Tasks, subtasks, títulos, descrições, critérios de aceitação e documentação de planejamento estão em português.
- [ ] Nomes de arquivos, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis e constantes estão em inglês.
- [ ] Comentários, Javadocs, logs, mensagens de exceção, nomes de testes e configurações técnicas estão em inglês.
- [ ] Endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts e variáveis de ambiente estão em inglês.
- [ ] O conceito, as prioridades, milestones, dependências, Project 16 e Kanban foram preservados, salvo solicitação explícita.
- [ ] As validações existentes foram executadas e `git diff --check` está limpo.

Quando tasks de implementação fornecerem CI e `run.sh`, ambos devem validar automaticamente este padrão de idioma. Este documento não cria essas ferramentas.
