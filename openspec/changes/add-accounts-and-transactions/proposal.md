# Proposta: Contas, movimentos manuais e saldo agregado

## Contexto

O Personal Finance OS não tem hoje qualquer código. A hipótese central do produto — que a
captura automática reduz drasticamente o esforço de gestão financeira — só é mensurável
contra uma linha de base: **quanto custa fazer isto à mão**. A Manual Entry Rate, métrica-mãe
do produto, não existe enquanto não existir entrada manual.

O utilizador-alvo em Moçambique não tem uma conta, tem quatro ou cinco realidades
paralelas: salário no banco, M-Pesa para o dia-a-dia, dinheiro físico, eventualmente um
cartão. E move dinheiro entre elas constantemente — levantar do banco para o M-Pesa é
rotina, não é despesa. A pergunta "quanto tenho?" não tem resposta hoje sem somar isto de
cabeça, e a maior parte das apps responde mal porque conta transferências como gasto.

Esta é também a mudança que fixa três decisões que ficam caras se forem tomadas mais tarde:
**representação monetária** (inteiro em centavos), **saldo derivado** em vez de saldo
materializado, e **transferência como par atómico de lançamentos** em vez de duas
transações soltas.

## Intenção

Depois desta mudança, o utilizador cria as suas contas reais, regista o que gasta e recebe,
move dinheiro entre contas sem sujar as estatísticas, e vê a soma de tudo num só número —
offline, sem conta de utilizador, sem rede.

## Âmbito

**Incluído**

- Criar, editar, arquivar, reactivar e eliminar contas dos tipos `BANK`, `M_PESA`, `CASH`,
  `CARD`, `OTHER`, com saldo inicial e moeda
- Registo manual de despesas e receitas, com edição e eliminação
- Transferências entre contas, neutras face a receita e despesa
- Cálculo do saldo por conta e do saldo agregado das contas activas
- Listagem de movimentos por conta
- Fundação de persistência local (Room, esquema v1) e representação monetária em centavos

**Fora de âmbito**

- Categorias — os movimentos nascem sem categoria; entra em `add-transaction-categories`
- Recorrências, dashboard, projecção de cashflow
- Captura automática por notificação
- Bloqueio biométrico da aplicação — mudança dedicada `add-app-lock`, imediatamente a seguir
- Encriptação da base em repouso — ver *Riscos*, A1
- Multi-moeda e conversão cambial: a coluna `currency` existe no esquema, mas MZN é o único
  valor aceite
- Anexos, recibos, notas longas, etiquetas, divisão de movimento por várias contas
- Exportação, backup, sincronização
- Ícones, cores e qualquer personalização visual de conta

## Impacto

| Área | Impacto |
|---|---|
| Utilizadores | Primeira superfície utilizável; define o modelo mental de conta e de movimento |
| Sistemas / integrações | Nenhum. Zero rede, zero terceiros |
| Dados | Cria o esquema v1 da base local. Toda mudança futura migra a partir daqui |
| Processos | Estabelece o ciclo OpenSpec como forma de trabalho do projecto |

## Riscos

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Dinheiro em vírgula flutuante contamina o produto todo | Baixa | Muito alto | Não-negociável em `project.md`; tipo `Money` sem construtor a partir de `Double`; testes de precisão |
| Saldo materializado dessincroniza do histórico | Média | Alto | Saldo sempre derivado; não existe coluna `balance` |
| Transferência gravada pela metade deixa dinheiro a evaporar-se | Média | Muito alto | Os dois lançamentos numa única transação de base de dados; cenário de falha especificado e testado |
| **A1** — Base financeira em claro num dispositivo perdido, com root ou ligado por `adb` | Média | Alto | **Risco aceite.** Mitigação parcial decidida: bloqueio biométrico em `add-app-lock`, `allowBackup=false`, `FLAG_SECURE`. Encriptação em repouso fica para V1.1 — ver nota abaixo |
| Âmbito grande demais para uma revisão útil | Média | Médio | Duas capacidades, mas uma só fatia vertical; se o `apply` derrapar, a fronteira natural de corte é entre contas e movimentos |
| Esquema v1 mal desenhado obriga a migrações dolorosas | Média | Médio | Campos de auditoria desde o início; `exportSchema = true`; teste de migração escrito já na v1 |

> **Nota sobre A1.** O bloqueio biométrico protege contra o atacante mais provável — quem
> tem o telemóvel na mão — mas não contra extracção do ficheiro por `adb`, por root ou por
> análise forense. Este risco residual é aceite conscientemente para o MVP e reavaliado
> antes de a app sair de distribuição interna.

## Critérios de aceitação

- O utilizador cria as suas contas reais, regista uma semana de movimentos à mão e vê o
  saldo de cada conta e o total baterem certo ao centavo.
- Levantar dinheiro do banco para o M-Pesa não aparece como despesa em lado nenhum.
- Corrigir ou apagar um movimento repõe os saldos exactamente onde estavam.
- Tudo funciona em modo avião, desde uma instalação limpa.
- Arquivar uma conta preserva o histórico e retira-a do total, sem apagar nada.

## Referências

- Especificação funcional: `Personal Finance OS — Product Vision & MVP`, Módulos 01 e 02,
  US-001 a US-005
- Constituição: `openspec/project.md`
- Mudança seguinte em dependência directa: `add-app-lock`
