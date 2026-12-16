# Contribuição

Este guia vale para desenvolvedores e IAs que contribuem com a fase 5. Faça mudanças pequenas, preserve as convenções existentes e altere somente o escopo da task. A fonte local do backlog é `docs/planning/BACKLOG.md`.

## Idioma do planejamento e dos artefatos técnicos

Tasks, subtasks, títulos de issues, descrições, critérios de aceitação e documentação de planejamento devem estar em português. O pitch, o relatório, a documentação de entrega e os textos exibidos a usuários brasileiros também podem estar em português quando o projeto exigir.

Código e identificadores técnicos devem estar em inglês. A regra inclui nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints HTTP, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas.

Use nomes como `WaitingInterest`, `createOffer`, `interestId`, `OFFER_CREATED`, `PENDING`, `VagaCertaTable`, `EntityStateIndex` e `AWS_REGION`. Não traduza esses nomes. A mesma regra vale para nomes de arquivos, métodos de teste, comandos shell e nomes de recursos de deploy. A documentação em português deve explicar os identificadores técnicos sem renomeá-los.

Mantenha os contratos estáveis. Use os paths e campos em inglês já definidos no backlog, preserve o vocabulário de eventos e estados e não introduza grafias alternativas para o mesmo identificador.

## Disciplina do backlog e das tasks

Preserve as 26 tasks e seus títulos, descrições, critérios de aceitação, prioridades, milestones, dependências, ordem e conceito. Não edite o Project 16 ou o Kanban como efeito colateral. Não adicione código de aplicação, infraestrutura, secrets, configuração de deploy ou implementação de CI a uma task somente documental.

## Checklist de revisão

Antes de abrir ou concluir uma task, confirme:

- [ ] Tasks, subtasks, títulos, descrições, critérios de aceitação e documentação de planejamento estão em português.
- [ ] Identificadores técnicos e nomes de arquivos estão em inglês.
- [ ] Packages, classes, interfaces, métodos, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção e nomes de testes estão em inglês.
- [ ] Endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas estão em inglês.
- [ ] O conceito, a prioridade, a milestone, a dependência, a estrutura do backlog, o Project 16 e o Kanban não foram alterados.
- [ ] As validações existentes passam, `git diff --check` está limpo e somente arquivos pretendidos estão no stage.

Quando as tasks de implementação fornecerem CI e `run.sh`, ambos devem validar este padrão de idioma e falhar diante de violações. Este guia não cria essas ferramentas.
