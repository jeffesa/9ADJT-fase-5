# Contributing

Este guia vale para desenvolvedores e IAs que contribuem com a fase 5. Faça mudanças pequenas, preserve as convenções existentes e altere somente o escopo da task. A fonte local do backlog é `docs/planning/BACKLOG.md`.

## Technical naming standard

All technical identifiers and technical artifacts must use English. This includes code file names, directories, packages, classes, interfaces, methods, functions, variables, constants, comments, Javadocs, technical logs, exception messages, test names, HTTP endpoints, JSON fields, events, states, DynamoDB tables and indexes, AWS resources, scripts, environment variables and technical configuration.

Use names such as `WaitingInterest`, `createOffer`, `interestId`, `OFFER_CREATED`, `PENDING`, `VagaCertaTable`, `EntityStateIndex` and `AWS_REGION`. Do not translate these names into Portuguese. The same rule applies to filenames, test methods, shell commands and deployment resource names.

## Technical identifiers versus delivery text

A technical identifier is consumed by code, a protocol, a test, an integration, an operational tool or a cloud service. It must remain in English even when documentation explains it in Portuguese. Delivery text is written for people: documentation, pitch, report and text shown to Brazilian users when required by the project. Portuguese is permitted only in those delivery categories. User-facing Portuguese must not rename an endpoint, JSON field, event, state, resource or configuration key.

Keep contracts stable. Use the existing English paths and fields in the backlog, preserve event and state vocabulary, and avoid introducing alternate spellings for the same identifier.

## Backlog and task discipline

Preserve all 26 tasks and their titles, descriptions, acceptance criteria, priorities, milestones, dependencies, order and concept. Do not edit Project 16 or the Kanban as a side effect. Do not add application code, infrastructure, secrets, deploy configuration or CI implementation to a documentation-only task.

## Review checklist

Before opening or completing a task, confirm:

- [ ] Technical identifiers and filenames are in English.
- [ ] Packages, classes, interfaces, methods, variables, constants, comments, Javadocs, logs, exception messages and test names are in English.
- [ ] Endpoints, JSON fields, events, states, DynamoDB tables/indexes, AWS resources, scripts, environment variables and technical configuration are in English.
- [ ] Portuguese is limited to required documentation, pitch, report and Brazilian user-facing text.
- [ ] The task did not change its concept, priority, milestone, dependency, backlog structure, Project 16 or Kanban.
- [ ] Existing validation commands pass, `git diff --check` is clean and only intended files are staged.

When the implementation tasks provide CI and `run.sh`, both must validate this language standard and fail on violations. This contribution guide does not create those tools.
