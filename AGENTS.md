# Repository Agent Instructions

## Scope

Este repositório contém o planejamento da fase 5 do projeto Vaga Certa SUS. Agentes devem trabalhar somente no escopo solicitado, preservar as 26 tasks e evitar alterações em fases anteriores, no Project 16 e no Kanban quando a task não pedir isso.

A fonte local do backlog é `docs/planning/BACKLOG.md`. Preserve títulos, descrições, prioridades, milestones, dependências, ordem e conceito das tasks. Não crie código de aplicação, infraestrutura, secrets, deploy ou workflows sem solicitação explícita.

## Global technical-language rule

Use English for every technical identifier and technical artifact, including:

- code file names, directories, packages, classes, interfaces, methods, functions, variables and constants;
- comments, Javadocs, technical logs, exception messages and test names;
- HTTP endpoints, JSON fields, event names and state names;
- DynamoDB table names, index names and key attributes;
- AWS resources, scripts, environment variables and technical configuration keys or values.

A technical identifier names or controls behavior in code, a contract, an integration, an operational system or a deployment. Examples are `SlotOffer`, `POST /v1/slots`, `patientId`, `OFFER_CREATED`, `AVAILABLE`, `VagaCertaTable`, `EntityStateIndex` and `AWS_REGION`.

Delivery text is prose intended for a person rather than a parser or runtime. Portuguese is allowed only in documentation, pitch, report and user-facing text for Brazilian users when the project requires it. A Portuguese explanation around a code identifier is allowed; translating the identifier, endpoint, JSON field, event, state, resource or configuration key is not.

## Agent workflow

Before changing files, read the applicable task and existing repository conventions. Make the smallest change that satisfies the task. Keep temporary issue exports outside the repository. Never include unrelated working-tree changes in a commit.

Before concluding a task, check:

- [ ] Technical names use English, including files, packages, classes, interfaces, methods, variables and constants.
- [ ] Comments, Javadocs, logs, exception messages, test names and technical configuration use English.
- [ ] HTTP endpoints, JSON fields, events, states, DynamoDB names, AWS resources, scripts and environment variables use English.
- [ ] Portuguese appears only in allowed documentation, pitch, report or Brazilian user-facing text.
- [ ] The task concept, priorities, milestones, dependencies, Project 16 and Kanban were preserved unless explicitly requested otherwise.
- [ ] Existing validation commands were run once and the diff was reviewed with `git diff --check`.

When these implementation tasks exist, CI and `run.sh` must validate this language standard automatically. This document does not create either tool.
