# Contexto do Projecto — Personal Finance OS

> Constituição do projecto. É injectada em todos os artefactos OpenSpec gerados.
> Linhas marcadas com `⚠️ PENDENTE` esperam decisão do Amarildo antes do primeiro `apply`.

## Propósito

Aplicação Android de finanças pessoais para o contexto moçambicano que **captura
automaticamente** transações a partir de notificações financeiras autorizadas (M-Pesa,
bancos), as interpreta e categoriza, e projecta o saldo dos próximos 30 dias.

O problema que resolve não é "registar despesas" — é este: *as pessoas sabem quanto têm
hoje, mas não sabem quanto podem gastar hoje sem comprometer o futuro.*

Utilizador-alvo: profissional com salário mensal, uma ou mais contas bancárias, M-Pesa,
dinheiro físico, despesas familiares recorrentes (renda, escola, transporte) e objectivos
de poupança.

## Stack e versões

- Linguagem / runtime: Kotlin, JVM target 17
- UI: Jetpack Compose (Material 3)
- Persistência: Room sobre SQLite, `exportSchema = true`
- Trabalho em segundo plano: WorkManager
- Captura automática: `NotificationListenerService` (Android)
- Chaves: Android Keystore
- Futuro (fora do MVP): CameraX + ML Kit para recibos
- `minSdk` 24 (Android 7.0) / `targetSdk` 35 — escolhido por alcance: em Moçambique há
  base instalada relevante em Android 7 e 8
- **Core library desugaring obrigatório** (`isCoreLibraryDesugaringEnabled = true`).
  Consequência directa do `minSdk` 24: `java.time` só existe nativamente a partir da API 26,
  e o domínio usa `LocalDate` e `Instant`. Sem desugaring, a app rebenta em Android 7 e 8
- Injecção de dependências: **manual** no MVP — um contentor de aplicação simples que
  constrói repositórios e use cases. Hilt entra por proposta própria quando o grafo o
  justificar, não antes

## Arquitectura em uma página

**Local-first, offline-first.** A base de dados no dispositivo é a fonte de verdade.
Não existe servidor no MVP.

```
UI (Compose)  →  ViewModel  →  Use cases (domínio puro)  →  Repositórios  →  Room
                                                                              ↑
Capture Layer (NotificationListener → Parser → Candidate) ─────────────────────┘
```

Três camadas, sem excepção:

- **`ui/`** — Compose + ViewModel. Não conhece Room nem entidades de persistência.
- **`domain/`** — modelo e regras de negócio em Kotlin puro, sem dependências de Android.
  É aqui que vivem saldo, cashflow, categorização e confiança. Testável em JVM pura.
- **`data/`** — Room, DAOs, mappers, fontes de captura.

Motores de negócio previstos (a nascer mudança a mudança, não todos de uma vez):
Transaction Intelligence (Parser, Normalizer, Merchant Resolver, Category Engine,
Duplicate Detector, Confidence Engine) e Financial Intelligence (Cashflow, Budget, Goal,
Subscription Detector, Forecast).

## Convenções

- Nomenclatura: código, entidades e nomes de ficheiros em **inglês**; specs, proposals e
  documentação em **português**. Domínios de spec seguem capacidades de negócio
  (`contas`, `transacoes`, `captura-automatica`), nunca camadas técnicas.
- Organização de ficheiros: por funcionalidade e depois por camada
  (`feature/accounts/{ui,domain,data}`), não por camada global.
- Tratamento de erros: o domínio devolve resultados tipados (`Result` selado), não lança
  excepções para controlo de fluxo. A UI mostra sempre mensagem accionável, nunca stack trace.
- Registo de log: nunca valores monetários, nomes de contas, números de conta/telemóvel
  nem texto integral de notificações. Em `release`, log de diagnóstico desligado.
- Estilo de commits: `feat(<domínio>): <o que mudou>   [refs: <nome-da-mudanca> 1.2]`

## Testes

- Framework: JUnit5 + kotlin.test para domínio; Room in-memory para DAOs;
  Compose UI Test para os ecrãs críticos; Turbine para `Flow`.
- Teste obrigatório: **todo o motor de cálculo** (saldos, cashflow, forecast), **todo
  parser de notificação**, deduplicação e regras de categorização. Cada cenário
  Given/When/Then de uma spec tem um teste correspondente — sem excepção.
- Como correr: `./gradlew test connectedAndroidTest`

## Não-negociáveis

- Dados financeiros **não saem do dispositivo** sem acção explícita e informada do
  utilizador. Nenhuma sincronização silenciosa, nenhum SDK de analytics com payload financeiro.
- Nenhuma funcionalidade do MVP pode depender de rede. Sem Internet, a app funciona na íntegra.
- Valores monetários armazenados e calculados em **unidades inteiras mínimas (centavos, `Long`)**.
  `Float` e `Double` são proibidos em qualquer caminho que toque dinheiro.
- **Sem permissão `READ_SMS`** no MVP — política Google Play. A captura assenta em
  `NotificationListenerService`, com consentimento explícito.
- Todo saldo e toda projecção têm de ser **explicáveis**: o utilizador pode ver de que
  transações resulta qualquer número apresentado.
- Nenhuma transação capturada automaticamente altera saldos sem confirmação do utilizador
  no MVP (registo automático só com o motor de confiança maduro, em V1.1+).
- `android:allowBackup="false"` — a base de dados financeira não vai para backup do Google.

## Fora de âmbito por princípio

- Aconselhamento financeiro regulado, recomendação de produtos ou investimentos
- Execução de transferências ou pagamentos reais
- Open Banking e integração directa com bancos (só V3.0)
- iOS e multi-país (o MVP é Android + MZN + Moçambique)
- Servidor obrigatório, conta de utilizador obrigatória, login em nuvem
- Leitura de SMS

## Integrações externas

| Sistema | Protocolo | Direcção | Responsável |
|---|---|---|---|
| M-Pesa / bancos (MVP) | Notificações Android, leitura passiva | Entrada | App (sem contrato com terceiro) |
| Open Banking (V3.0) | A definir | Bidireccional | A definir |

## Ambientes

| Ambiente | Finalidade | Como se promove código |
|---|---|---|
| `debug` (local) | Desenvolvimento, dados sintéticos | Build local |
| `internal` (Play Console) | Teste em dispositivo real, dados reais do próprio autor | Merge em `main` |
| `production` | Distribuição | Tag de release |

Dados reais de terceiros nunca entram em `debug`.

## Glossário

| Termo | Significado |
|---|---|
| M-Pesa | Carteira móvel da Vodacom Moçambique; conta de tipo `M_PESA` |
| MZN / MT | Metical moçambicano; moeda base do MVP |
| Transaction Candidate | Transação extraída de uma notificação, ainda por confirmar |
| Confidence | Grau de certeza (0–1) da interpretação automática de uma transação |
| Safe-to-spend | Quanto o utilizador pode gastar sem comprometer compromissos futuros |
| Compromisso recorrente | Despesa/receita previsível e periódica (renda, escola, salário) |
| Manual Entry Rate | % de transações que exigiram introdução manual — métrica-mãe do produto |
| Saldo agregado | Soma dos saldos de todas as contas activas |
| Conta arquivada | Conta que deixou de ser usada; preserva histórico, sai do saldo agregado |
