# Design — Contas, movimentos manuais e saldo agregado

## Abordagem escolhida

Duas funcionalidades, três camadas cada, com o domínio em Kotlin puro e sem dependências de
Android, para que todo o cálculo de dinheiro seja testável em JVM sem emulador.

```
feature/accounts/{ui,domain,data}
feature/transactions/{ui,domain,data}
core/money/          Money, formatação e parsing pt-MZ
core/database/       Room, esquema v1, migrações
```

O domínio define as interfaces de repositório; `data/` implementa-as. A UI nunca vê
entidades Room. A regra de dependência aponta sempre para dentro.

**Dinheiro.** Um `value class Money(val minor: Long)` com aritmética própria e sem qualquer
construtor a partir de `Double`. Se não existir forma de criar `Money` a partir de vírgula
flutuante, o não-negociável do `project.md` deixa de depender de disciplina e passa a ser
garantido pelo compilador. `Money.parse` para entrada do utilizador, `Money.format` para
apresentação em `pt-MZ`.

**Saldo derivado, nunca materializado.** O saldo é
`initial_balance_minor + SUM(signed_amount_minor WHERE status = CONFIRMED)`, calculado por
consulta agregada e exposto como `Flow`. Não existe coluna `balance` — assim é impossível
dessincronizar. Se a agregação se tornar lenta com dezenas de milhares de movimentos (não é
o caso a esta escala), a optimização será uma tabela de snapshot mensal, decidida por nova
mudança.

**Sinal no montante, tipo à parte.** `signed_amount_minor` guarda o efeito no saldo
(negativo é saída) e `type` guarda a intenção (`INCOME`, `EXPENSE`, `TRANSFER`). O saldo
soma cegamente a coluna com sinal; as estatísticas de receita e despesa filtram por `type`,
excluindo `TRANSFER`. É por isso que uma transferência nunca contamina os totais — não é
uma regra escrita num relatório, é a forma do dado.

**Transferência como par atómico.** Dois lançamentos com o mesmo `transfer_group_id`, um
negativo na origem e outro positivo no destino, gravados dentro de uma única transação de
base de dados. Eliminar um elimina o grupo. Nunca existe meia transferência.

**Moeda.** Coluna `currency` em contas e movimentos desde a v1, com `'MZN'` como único
valor aceite pelo domínio no MVP. A coluna custa nada agora e evita uma migração de dados
desagradável quando o multi-moeda chegar; a validação no domínio garante que a capacidade
não é usada acidentalmente antes de estar especificada.

## Alternativas consideradas

| Alternativa | Porque foi rejeitada |
|---|---|
| `BigDecimal` para montantes | Correcto, mas caro em objectos, exige conversores Room e convida a `BigDecimal(double)`, que reintroduz o erro. `Long` em centavos é exacto e suficiente para MZN |
| Coluna `balance` actualizada a cada movimento | Mais rápida a ler, mas cria duas fontes de verdade para o número mais importante da app. Num produto cujo princípio é a explicabilidade, é inaceitável |
| Transferência como um único registo com duas contas | Simplifica a escrita e complica tudo o resto: o saldo de cada conta deixa de ser uma soma simples e passa a precisar de lógica condicional em cada consulta |
| Montante sempre positivo com sinal derivado do tipo | Empurra a interpretação do sinal para todos os sítios que somam. Uma coluna com sinal deixa o SQL trivial e sem ramificações |
| Sem coluna `currency`, MZN implícito | Mais simples hoje, migração de dados amanhã. A coluna é barata; a migração não |
| Multi-moeda com conversão cambial | Exigiria taxas de câmbio, logo rede, logo violação do offline-first |
| SQLDelight / Realm / ObjectBox em vez de Room | Room é o caminho de menor atrito com WorkManager e Compose; SQLite é neutro, inspeccionável e eterno, e a base local é o activo do produto |
| Bloquear despesa que deixe o saldo negativo | O dinheiro real fica negativo — cartões, descobertos, dinheiro esquecido. Bloquear obrigaria o utilizador a mentir à app; avisar mantém o registo verdadeiro |
| Permitir movimentos com data futura | Confundiria movimento com compromisso. Compromissos futuros pertencem a `add-recurring-commitments` e à projecção |

## Modelo de dados (esquema v1)

```sql
accounts
  id                     TEXT PK        -- UUID v4
  name                   TEXT NOT NULL  -- índice único sobre nome normalizado das activas
  type                   TEXT NOT NULL  -- BANK|M_PESA|CASH|CARD|OTHER
  currency               TEXT NOT NULL DEFAULT 'MZN'
  initial_balance_minor  INTEGER NOT NULL DEFAULT 0
  archived_at            INTEGER NULL
  created_at             INTEGER NOT NULL
  updated_at             INTEGER NOT NULL

transactions
  id                     TEXT PK
  account_id             TEXT NOT NULL REFERENCES accounts(id) ON DELETE RESTRICT
  type                   TEXT NOT NULL      -- INCOME|EXPENSE|TRANSFER
  signed_amount_minor    INTEGER NOT NULL   -- negativo = saída
  currency               TEXT NOT NULL      -- igual à da conta
  occurred_at            INTEGER NOT NULL   -- data do movimento, nunca futura
  description            TEXT NULL
  source                 TEXT NOT NULL      -- MANUAL nesta mudança
  status                 TEXT NOT NULL      -- PENDING|CONFIRMED|IGNORED
  transfer_group_id      TEXT NULL          -- preenchido nos dois lados de uma transferência
  created_at             INTEGER NOT NULL
  updated_at             INTEGER NOT NULL
  INDEX (account_id, status)
  INDEX (occurred_at DESC)
  INDEX (transfer_group_id)
```

`ON DELETE RESTRICT` implementa ao nível da base a protecção do histórico — mesmo que uma
futura camada de código se engane, a base recusa. As colunas `source` e `status` já existem
na v1 embora só tomem um valor cada nesta mudança: é o encaixe onde `add-notification-capture`
entra sem migração.

## Contratos

```kotlin
interface AccountRepository {
    fun observeActive(): Flow<List<AccountWithBalance>>
    fun observeAggregateBalance(): Flow<Money>
    suspend fun create(draft: AccountDraft): Result<AccountId, AccountError>
    suspend fun edit(id: AccountId, name: String, type: AccountType): Result<Unit, AccountError>
    suspend fun archive(id: AccountId): Result<Unit, AccountError>
    suspend fun unarchive(id: AccountId): Result<Unit, AccountError>
    suspend fun delete(id: AccountId): Result<Unit, AccountError>   // falha se houver movimentos
}

interface TransactionRepository {
    fun observeByAccount(id: AccountId): Flow<List<Transaction>>
    suspend fun record(draft: TransactionDraft): Result<TransactionId, TransactionError>
    suspend fun transfer(from: AccountId, to: AccountId, amount: Money,
                         date: LocalDate, note: String?): Result<TransferId, TransactionError>
    suspend fun edit(id: TransactionId, draft: TransactionDraft): Result<Unit, TransactionError>
    suspend fun delete(id: TransactionId): Result<Unit, TransactionError>  // apaga o grupo, se for transferência
}

sealed interface AccountError {
    data object NameBlank; data object NameTaken
    data object NegativeBalanceNotAllowed; data object UnsupportedCurrency
    data object HasTransactions; data object Archived; data object NotFound
}

sealed interface TransactionError {
    data object AmountNotPositive; data object FutureDate
    data object AccountArchived; data object SameAccount
    data object CurrencyMismatch; data object NotFound
}
```

Erros tipados, não excepções: cada cenário de erro das specs corresponde a um valor destes
conjuntos e a uma mensagem accionável na UI.

## Migração e compatibilidade

Esquema v1 inaugural — não há migração a fazer, há uma a preparar. `exportSchema = true`
com o JSON versionado em `app/schemas/`, e um teste de migração escrito já nesta mudança,
para que a v2 nasça com a rede de segurança montada. `fallbackToDestructiveMigration` está
proibido, em qualquer variante de build.

## Pontos de falha e comportamento degradado

| Falha | Comportamento |
|---|---|
| Base corrompida ou ilegível | A app não arranca em silêncio nem apaga: ecrã de erro com opção de exportar o ficheiro para diagnóstico |
| Escrita interrompida (bateria, kill) | Toda a operação corre em transação Room; ou fica tudo ou não fica nada |
| Transferência falha no segundo lançamento | Rollback da transação inteira; nenhum dos lados é gravado |
| Duas escritas concorrentes na mesma conta | Room serializa; o `Flow` reemite e a UI reflecte o estado final |
| Nome único perdido por concorrência | Restrição única na base, não apenas validação na UI |
| Migração futura falha | Falhar em fechado e pedir intervenção, nunca apagar finanças |

---

## Análise de segurança — add-accounts-and-transactions

**Âmbito verificado:** armazenamento local de dados financeiros pessoais, integridade
aritmética e transaccional dos movimentos, validação da entrada do utilizador, superfícies
de saída (logs, backup, ecrã), dependências.

**Não aplicável:** autenticação e autorização de servidor (app local e mono-utilizador, sem
sessão nem privilégios), validação de fronteira de rede (não há rede), integrações com
terceiros, upload de ficheiros, gestão de segredos (não há credenciais nesta mudança).

**Modelação de ameaças em quatro perguntas**

1. *O que vale a pena proteger?* O histórico financeiro do utilizador — saldos, nomes de
   contas, padrões de gasto — e a integridade aritmética e transaccional dos registos.
2. *Quem é o atacante plausível?* Não é um estranho remoto: é quem tem o telemóvel na mão.
   Familiar, colega, ladrão, técnico de reparação. Secundariamente, outra aplicação com
   acesso a backups ou a `adb`, e SDKs de terceiros dentro da própria app.
3. *Por onde entra?* Formulários de conta e de movimento (nome, montante, data, descrição),
   ficheiro da base em `/data/data`, backup do Google, logs, capturas de ecrã e o
   multitasking.
4. *O que acontece se falhar?* Exposição do retrato financeiro completo do utilizador, ou
   corrupção silenciosa de saldos. A app não executa pagamentos, logo não há dinheiro a
   mover — mas o dano de privacidade é irreversível e a perda de confiança nos números mata
   o produto.

### Bloqueadores

**B1 — Backup do sistema activo por omissão.** Sem `android:allowBackup="false"` e
`dataExtractionRules` restritivos, a base financeira sai do dispositivo para a conta Google
sem qualquer decisão consciente, contradizendo o não-negociável de privacidade.
*Correcção:* desactivar no manifesto. *Verificação:* `adb backup` não produz a base.

**B2 — Ausência de restrição única ao nível da base.** Validar o nome só na UI deixa a porta
aberta a duplicados por concorrência ou por caminho de código futuro; contas duplicadas
corrompem o saldo agregado, que é o número que o utilizador vê primeiro.
*Correcção:* índice único sobre o nome normalizado das contas activas.
*Verificação:* teste que insere duplicado directamente pelo DAO e espera falha.

**B3 — Transferência não atómica.** Dois lançamentos gravados fora de uma transação única
podem deixar dinheiro a desaparecer de uma conta sem aparecer na outra, sem erro visível.
É o pior tipo de falha neste produto: silenciosa e num número em que o utilizador confia.
*Correcção:* `@Transaction` sobre a operação completa, com `transfer_group_id` atribuído
antes da escrita. *Verificação:* teste que injecta falha no segundo lançamento e confirma
que nenhum dos dois persiste.

**B4 — Entrada de montante sem validação de limites.** Um montante colado com dezenas de
dígitos pode transbordar `Long` na agregação e produzir saldos absurdos ou negativos por
overflow. *Correcção:* limite de magnitude (por exemplo, 10¹² centavos) validado na
fronteira, com lista de caracteres permitidos no campo. *Verificação:* teste de fronteira
com o valor máximo aceite e com o primeiro valor recusado.

### Recomendações

- **R1 (alta)** — Nenhum montante, nome de conta, identificador ou descrição de movimento
  em logs, em qualquer nível, mesmo em `debug`. Um filtro no wrapper de logging é mais
  fiável do que disciplina.
- **R2 (alta)** — Nenhuma dependência de analytics, crash reporting ou publicidade. Cada SDK
  é uma decisão de privacidade, não uma decisão técnica, e deve passar por proposta própria.
- **R3 (média)** — `FLAG_SECURE` nos ecrãs com saldos e listagens, excluindo a app das
  capturas de ecrã e da pré-visualização de multitasking.
- **R4 (média)** — R8/ProGuard activo em `release`, sem depender disso para segurança.
- **R5 (média)** — Nenhum dado financeiro real em testes ou em `debug`; fixtures sintéticas.
- **R6 (baixa)** — Limites de comprimento no nome da conta e na descrição do movimento,
  contra entradas absurdas e problemas de apresentação.

### Riscos aceites

**A1 — Base de dados em claro; protecção limitada ao bloqueio da aplicação.**
*Decisão do responsável do produto (Amarildo):* implementar bloqueio biométrico na mudança
`add-app-lock`, imediatamente a seguir a esta, e adiar a encriptação em repouso para V1.1.

O que fica coberto: acesso casual ao dispositivo desbloqueado, que é o vector mais provável.
O que **não** fica coberto, e é aceite conscientemente: extracção do ficheiro por `adb` com
depuração activa, por root, por recuperação personalizada ou por análise forense; e leitura
por outra aplicação num dispositivo comprometido. Mitigações parciais em vigor:
`allowBackup=false` (B1) e `FLAG_SECURE` (R3).

*Reavaliação obrigatória* antes de a aplicação sair de distribuição interna, e imediatamente
caso o âmbito passe a incluir sincronização ou exportação de dados.

### Verificação

- `adb backup` do pacote não contém o ficheiro da base — B1
- Teste de DAO: nome duplicado falha ao nível da base — B2
- Teste de falha injectada: transferência interrompida não deixa lançamento nenhum — B3
- Teste de fronteira: montante máximo aceite e primeiro montante recusado — B4
- Inspecção de `logcat` num fluxo completo (criar conta, registar, transferir, editar,
  eliminar): nenhum montante nem nome visível — R1
- `./gradlew dependencies` revisto: nenhuma dependência de rede ou telemetria — R2
