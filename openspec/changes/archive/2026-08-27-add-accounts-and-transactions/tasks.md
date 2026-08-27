# Tasks — add-accounts-and-transactions

> 44 cenários especificados entre os domínios `contas` e `transacoes`. As tarefas de teste
> estão agrupadas por requisito, mas cada cenário tem de ter o seu teste — a tarefa só se
> marca quando todos os cenários do grupo passam.
>
> **Correcção (revisão pós-implementação):** a contagem de 44 estava errada. A leitura
> linha-a-linha das duas specs dá 56 cenários (32 em `contas`, 24 em `transacoes`). O mapa
> completo cenário → ficheiro de teste está no corpo da PR / na resposta de revisão, não
> aqui — mantém-se este número por ser a contagem original do `propose`.

## 1. Fundação

- [x] 1.1 Projecto Android (Kotlin, Compose, `minSdk` 24, `targetSdk` 35) a compilar e a arrancar em dispositivo — verificado em emulador Pixel_API_24 (Android 7.0): app arranca, `MainActivity` fica resumida, sem crashes
- [x] 1.2 `allowBackup="false"` e `dataExtractionRules` restritivos no manifesto — B1
- [x] 1.3 Estrutura `core/money`, `core/database`, `feature/accounts`, `feature/transactions`; domínio sem imports de `android.*`
- [x] 1.4 Wrapper de logging que descarta montantes, nomes e descrições — R1
- [x] 1.5 Core library desugaring activo; `java.time` verificado em emulador API 24 — fluxo completo (LocalDate em uso em toda a app) correu sem erro em Pixel_API_24 (Android 7.0)
- [x] 1.6 Contentor de dependências manual (repositórios e use cases construídos num só sítio)

## 2. Dinheiro

- [x] 2.1 `value class Money(minor: Long)` com aritmética, sem construtor a partir de `Double`
- [x] 2.2 `Money.parse` e `Money.format` em `pt-MZ`, com limite de magnitude — B4
- [x] 2.3 Testes de precisão: persistência de 2.500,55 MT, soma exacta de 0,10+0,20+0,30, formatação de 49.950,00 MT, fronteira de montante máximo e recusado

## 3. Persistência (esquema v1)

- [x] 3.1 `AccountEntity` e `TransactionEntity` completas, DAOs e base Room com `exportSchema = true`
- [x] 3.2 Índice único sobre nome normalizado das contas activas — B2
- [x] 3.3 `ON DELETE RESTRICT` em `transactions.account_id`, verificado ao nível da base
- [x] 3.4 Consultas agregadas de saldo por conta e saldo total, expostas como `Flow`
- [x] 3.5 Operação de transferência anotada `@Transaction`, com `transfer_group_id` — B3
- [x] 3.6 Teste de DAO: nome duplicado falha na base — verificação de B2
- [x] 3.7 Teste de falha injectada: transferência interrompida não persiste nada — verificação de B3
- [x] 3.8 Teste de migração desde a v1 montado e a passar; `fallbackToDestructiveMigration` ausente do código

## 4. Domínio — contas

- [x] 4.1 `Account`, `AccountType` (cinco valores + fallback `OTHER` na leitura), `AccountDraft`, `AccountError`
- [x] 4.2 `CreateAccount` com validação de nome, saldo inicial por tipo e moeda MZN
- [x] 4.3 `EditAccount` (nome e tipo, nunca saldo)
- [x] 4.4 `ArchiveAccount` / `UnarchiveAccount` / `DeleteAccount` (recusa com movimentos)
- [x] 4.5 `AccountRepositoryImpl` e mappers entidade ↔ domínio

## 5. Domínio — movimentos

- [x] 5.1 `Transaction`, `TransactionType`, `TransactionDraft`, `TransactionError`
- [x] 5.2 `RecordTransaction`: montante positivo, data não futura, conta activa, moeda igual à da conta
- [x] 5.3 `EditTransaction`, incluindo mudança de conta com recálculo dos dois saldos
- [x] 5.4 `DeleteTransaction`, apagando o grupo inteiro quando é transferência
- [x] 5.5 `Transfer`: contas distintas, par de lançamentos com sinal simétrico, tipo `TRANSFER`
- [x] 5.6 Totais de receita e despesa excluem `TRANSFER` por construção da consulta

## 6. Testes de comportamento — domínio `contas` (26 cenários)

- [x] 6.1 Criação (4 cenários) e tipos suportados (2)
- [x] 6.2 Saldo inicial negativo restrito a `CARD` (2) e moeda única MZN (3)
- [x] 6.3 Edição sem alteração de saldo (2) e protecção do histórico na eliminação (2)
- [x] 6.4 Arquivo, reactivação e recusa de movimento em conta arquivada (4) — recusa de movimento verificada em `feature:transactions:data` (partilha o cenário com a spec `transacoes`)
- [x] 6.5 Saldo da conta, incluindo pendentes que não contam (4)
- [x] 6.6 Saldo agregado, estado vazio, arquivadas excluídas, cartão negativo (4)
- [x] 6.7 Offline: fluxo completo em modo avião e persistência entre sessões (2), com asserção de zero pedidos de rede

## 7. Testes de comportamento — domínio `transacoes` (18 cenários)

- [x] 7.1 Despesa: registo, montante inválido, saldo insuficiente com aviso, conta arquivada (4)
- [x] 7.2 Receita: salário e receita/despesa no mesmo dia (2)
- [x] 7.3 Data: futura recusada, hoje aceite, retroactiva aceite (3)
- [x] 7.4 Edição: montante, mudança de conta, recusa de conta arquivada (3)
- [x] 7.5 Eliminação: confirmada e cancelada (2)
- [x] 7.6 Transferência: entre contas, neutra nos totais, mesma conta recusada, eliminação do par, falha a meio (5)
- [x] 7.7 Listagem: ordem decrescente, estado vazio, desempate na mesma data (3)
- [x] 7.8 Moeda: herdada da conta, divergente recusada (2)

## 8. Interface

- [x] 8.1 `AccountListScreen`: contas activas com saldo individual e total em destaque
- [x] 8.2 Estado vazio de contas com convite a criar a primeira
- [x] 8.3 `AccountEditScreen`: criação e edição, com mensagem accionável por cada `AccountError`
- [x] 8.4 Confirmação ao arquivar conta com saldo ≠ 0, indicando o montante que sai do total
- [x] 8.5 `AccountDetailScreen`: listagem de movimentos com estado vazio
- [x] 8.6 `TransactionEditScreen`: despesa e receita, com selector de data limitado a hoje
- [x] 8.7 Ecrã de transferência, com origem e destino distintos e apresentação neutra (nem receita nem despesa)
- [x] 8.8 Aviso não bloqueante de saldo negativo após registo
- [x] 8.9 Confirmação de eliminação, com aviso explícito quando é transferência
- [x] 8.10 `FLAG_SECURE` nos ecrãs com saldos e listagens — R3 — confirmado em dispositivo: `dumpsys window` mostra `mAttrs.fl=0x81812100` para `MainActivity`, bit `0x2000` (`FLAG_SECURE`) presente
- [x] 8.11 Teste de UI: criar duas contas, registar despesa e receita, transferir, editar e eliminar, com o total correcto em cada passo — verde em `connectedDebugAndroidTest` no emulador Pixel_API_24

## 9. Verificação e fecho

- [x] 9.1 Os 56 cenários das duas specs (contagem corrigida — ver nota no topo) com teste correspondente a passar — 74 testes ao todo (56 de cenário, vários com par domínio+UI, + testes de infra B2/B3/migração/precisão/totais), todos verdes
- [x] 9.2 `./gradlew test connectedAndroidTest` verde na totalidade — `test` verde (74/74) e `connectedDebugAndroidTest` verde em Pixel_API_24
- [x] 9.3 `adb backup` não contém a base de dados — B1 — arquivo `.ab` produzido tem 41 bytes (só cabeçalho, sem payload de dados) — confirmado em Pixel_API_24
- [x] 9.4 `logcat` inspeccionado num fluxo completo: nenhum montante, nome ou descrição — R1 — logcat completo do fluxo (criar contas, despesa, receita, transferência) revisto: zero ocorrências de nomes ou montantes; só `CREATE_ACCOUNT OK` / `RECORD_TRANSACTION OK` / `TRANSFER OK`
- [x] 9.5 Árvore de dependências revista: nenhuma dependência de rede ou telemetria — R2 — `./gradlew :app:dependencies --configuration debugRuntimeClasspath`, 796 linhas, filtro `grep -icE "retrofit|okhttp|firebase|analytics|crashlytics|ktor|volley|apache\.http|google-services|com\.google\.android\.gms|play-services|sentry|bugsnag|amplitude|mixpanel|segment|adjust|appsflyer|facebook|admob"` → 0 ocorrências
- [x] 9.6 R8 activo em `release` e build de release a arrancar — R4 — `assembleRelease` com `minifyReleaseWithR8` conclui com sucesso
- [x] 9.7 Fluxo completo verificado em emulador API 24, não apenas no dispositivo de desenvolvimento — `connectedDebugAndroidTest` verde em Pixel_API_24 (Android 7.0)
- [x] 9.8 `openspec validate add-accounts-and-transactions --strict` passa
- [x] 9.9 PR aberto a referenciar `proposal.md`, com o risco A1 e o seu âmbito de aceitação citados no corpo — https://github.com/amigy85/Personal_Fin/pull/1, corpo com A1 citado directamente no texto
