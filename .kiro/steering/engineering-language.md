# Padrão de idioma de engenharia

Aplique esta regra a todas as tasks deste repositório.

## Regra

Tasks, subtasks, títulos de issues, descrições, critérios de aceitação e documentação de planejamento devem ser escritos em português. Português também é permitido no pitch, no relatório, na documentação de entrega e nos textos exibidos a usuários brasileiros quando o projeto exigir.

Código e identificadores técnicos devem permanecer em inglês: nomes de arquivos de código, diretórios técnicos, packages, classes, interfaces, métodos, funções, variáveis, constantes, comentários, Javadocs, logs, mensagens de exceção, nomes de testes, endpoints, campos JSON, eventos, estados, tabelas e índices DynamoDB, recursos AWS, scripts, variáveis de ambiente e configurações técnicas.

Um identificador técnico é interpretado, chamado, armazenado, testado ou publicado por um sistema. Exemplos: `SlotOffer`, `POST /v1/slots`, `offerId`, `OFFER_CREATED`, `AVAILABLE`, `VagaCertaTable` e `AWS_REGION`. A prosa em português não deve traduzir esses identificadores.

## Verificação da task

Antes de concluir uma task, verifique os nomes técnicos, contratos, testes, logs, configurações e nomes de infraestrutura; confirme que o texto de planejamento está em português e que os identificadores técnicos permanecem em inglês; preserve o escopo da task; execute as validações existentes; e revise `git diff --check`.

Quando tasks de implementação fornecerem CI e `run.sh`, ambos devem aplicar este padrão automaticamente. Não crie CI nem `run.sh` como parte desta regra de steering.
