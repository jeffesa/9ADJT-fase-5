# Engineering Language Standard

Apply this rule to every task in this repository.

## Rule

Keep all technical identifiers and technical artifacts in English: code filenames, packages, classes, interfaces, methods, functions, variables, constants, comments, Javadocs, logs, exception messages, test names, endpoints, JSON fields, events, states, DynamoDB tables and indexes, AWS resources, scripts, environment variables and technical configuration.

A technical identifier is parsed, invoked, stored, tested or deployed by a system. Examples include `SlotOffer`, `POST /v1/slots`, `offerId`, `OFFER_CREATED`, `AVAILABLE`, `VagaCertaTable` and `AWS_REGION`. Delivery text is prose for people. Portuguese is allowed only in documentation, pitch, report and Brazilian user-facing text when required. Portuguese prose must not translate technical identifiers.

## Task gate

Before completing a task, verify the technical names, contracts, tests, logs, configuration and infrastructure names; confirm that Portuguese is limited to the allowed delivery text; preserve the task scope; run the existing validations; and review `git diff --check`.

When implemented, CI and `run.sh` must enforce this standard automatically. Do not create either one as part of this steering rule.
