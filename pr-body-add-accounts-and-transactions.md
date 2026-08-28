## Resumo

Implementa `add-accounts-and-transactions` — ver `openspec/changes/add-accounts-and-transactions/proposal.md`.

Contas (`BANK`, `M_PESA`, `CASH`, `CARD`, `OTHER`) com saldo inicial e moeda, movimentos
manuais de despesa e receita, transferências entre contas como par atómico de lançamentos
neutro face a receita/despesa, saldo por conta e saldo agregado sempre derivados (nunca
materializados), tudo em `Long` de centavos. Esquema Room v1 com `exportSchema = true`,
índice único sobre nome normalizado das contas activas (B2), `ON DELETE RESTRICT` em
`transactions.account_id`, transferência em `@Transaction` com `transfer_group_id` (B3).

Domínio (`core:money`, `feature:accounts:domain`, `feature:transactions:domain`) é Kotlin
puro sem `android.*`, verificado pelo próprio grafo de módulos Gradle, não por convenção.

## Verificação

- 74 testes unitários (JVM + Robolectric), todos verdes — cobrem os 56 cenários das duas
  specs (`contas` e `transacoes`) mais os testes de infra-estrutura (B2, B3, migração,
  precisão monetária, construção das consultas de totais).
- `connectedDebugAndroidTest` verde em emulador Pixel API 24 (Android 7.0), incluindo o
  fluxo completo: criar duas contas, despesa, receita, transferência, editar e eliminar
  movimentos, com o total correcto em cada passo.
- `adb backup` do pacote produz um ficheiro de 41 bytes — só cabeçalho, sem dados — B1.
- `logcat` de um fluxo completo revisto: zero montantes, nomes ou descrições — apenas
  `CREATE_ACCOUNT OK` / `RECORD_TRANSACTION OK` / `TRANSFER OK` — R1.
- `./gradlew :app:dependencies --configuration debugRuntimeClasspath` revisto: nenhuma
  dependência de rede, analytics ou crash reporting — R2.
- `FLAG_SECURE` confirmado nos flags reais da janela em dispositivo (`0x2000` presente em
  `mAttrs.fl`) — R3.
- `assembleRelease` conclui com `minifyReleaseWithR8` activo — R4.

## Risco aceite — A1

> **A1 — Base de dados em claro; protecção limitada ao bloqueio da aplicação.**
> Base financeira em claro num dispositivo perdido, com root ou ligado por `adb`.
> Probabilidade média, impacto alto.
>
> **Risco aceite.** Decisão do responsável do produto (Amarildo): implementar bloqueio
> biométrico na mudança `add-app-lock`, imediatamente a seguir a esta, e adiar a
> encriptação em repouso para V1.1.
>
> O que fica coberto: acesso casual ao dispositivo desbloqueado, que é o vector mais
> provável. O que **não** fica coberto, e é aceite conscientemente: extracção do ficheiro
> por `adb` com depuração activa, por root, por recuperação personalizada ou por análise
> forense; e leitura por outra aplicação num dispositivo comprometido. Mitigações parciais
> já em vigor nesta mudança: `allowBackup=false` (B1) e `FLAG_SECURE` (R3).
>
> **Reavaliação obrigatória** antes de a aplicação sair de distribuição interna, e
> imediatamente caso o âmbito passe a incluir sincronização ou exportação de dados.

## Âmbito de aceitação (proposal.md)

- O utilizador cria as suas contas reais, regista uma semana de movimentos à mão e vê o
  saldo de cada conta e o total baterem certo ao centavo.
- Levantar dinheiro do banco para o M-Pesa não aparece como despesa em lado nenhum.
- Corrigir ou apagar um movimento repõe os saldos exactamente onde estavam.
- Tudo funciona em modo avião, desde uma instalação limpa.
- Arquivar uma conta preserva o histórico e retira-a do total, sem apagar nada.

## Por fazer

- 1.5 / 9.7 — fluxo completo já verificado em emulador API 24; falta o mesmo em dispositivo
  físico de gama baixa antes de distribuição interna.
- `add-app-lock` — bloqueio biométrico, mudança seguinte em dependência directa desta.
