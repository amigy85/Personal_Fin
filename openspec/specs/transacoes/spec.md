# Transacções

## Purpose

Regista despesas, receitas e transferências manuais entre contas, mantendo os saldos
sempre correctos, explicáveis e sem contaminação de transferências nos totais.

## Requirements

### Requirement: Registo manual de despesa
O sistema DEVE (MUST) permitir registar manualmente uma despesa indicando conta, montante, data e,
opcionalmente, descrição, ficando o movimento confirmado e a reduzir o saldo dessa conta.

#### Scenario: Despesa registada com sucesso
- GIVEN uma conta activa "M-Pesa" com saldo 10.000,00 MT
- WHEN o utilizador regista uma despesa de 2.500,00 MT nessa conta, com a data de hoje
- THEN o movimento fica com estado confirmado e origem manual
- AND o saldo da conta passa a 7.500,00 MT

#### Scenario: Montante zero ou negativo
- GIVEN o formulário de registo de despesa
- WHEN o utilizador submete o montante 0,00 MT ou um montante negativo
- THEN o movimento não é registado
- AND é apresentada a indicação de que o montante tem de ser superior a zero

#### Scenario: Saldo insuficiente
- GIVEN uma conta activa com saldo 1.000,00 MT
- WHEN o utilizador regista uma despesa de 2.500,00 MT nessa conta
- THEN o movimento é registado
- AND o saldo passa a −1.500,00 MT
- AND é apresentado um aviso de saldo negativo, sem bloquear o registo

#### Scenario: Conta arquivada
- GIVEN uma conta arquivada
- WHEN o utilizador tenta registar uma despesa nessa conta
- THEN a conta não aparece como destino possível do movimento

### Requirement: Registo manual de receita
O sistema DEVE (MUST) permitir registar manualmente uma receita, aumentando o saldo da conta
indicada.

#### Scenario: Salário registado
- GIVEN uma conta activa "Salário BCI" com saldo 40.000,00 MT
- WHEN o utilizador regista uma receita de 85.000,00 MT nessa conta
- THEN o saldo da conta passa a 125.000,00 MT

#### Scenario: Receita e despesa no mesmo dia
- GIVEN uma conta com saldo 0,00 MT
- WHEN são registadas na mesma data uma receita de 85.000,00 MT e uma despesa de 20.000,00 MT
- THEN o saldo da conta é 65.000,00 MT
- AND ambos os movimentos constam da listagem da conta

### Requirement: Data do movimento não futura
O sistema NÃO DEVE (MUST NOT) aceitar movimentos manuais com data posterior ao dia corrente;
compromissos futuros são representados como recorrências, não como movimentos.

#### Scenario: Movimento datado de amanhã
- GIVEN o formulário de registo de movimento
- WHEN o utilizador escolhe a data de amanhã
- THEN o movimento não é registado
- AND é apresentada a indicação de que a data não pode ser futura

#### Scenario: Movimento datado de hoje
- GIVEN o formulário de registo de movimento
- WHEN o utilizador mantém a data de hoje
- THEN o movimento é registado normalmente

#### Scenario: Movimento retroactivo
- GIVEN o formulário de registo de movimento
- WHEN o utilizador escolhe uma data de há três dias
- THEN o movimento é registado com essa data
- AND o saldo actual da conta reflecte-o

### Requirement: Edição de movimento
O sistema DEVE (MUST) permitir alterar o montante, a data, a descrição e a conta de um movimento
registado manualmente, recalculando de imediato os saldos afectados.

#### Scenario: Correcção de montante
- GIVEN uma despesa confirmada de 2.500,00 MT numa conta com saldo 7.500,00 MT
- WHEN o utilizador corrige o montante para 3.000,00 MT
- THEN o saldo da conta passa a 7.000,00 MT

#### Scenario: Movimento mudado de conta
- GIVEN uma despesa de 2.500,00 MT registada na conta A
- WHEN o utilizador a passa para a conta B
- THEN o saldo da conta A aumenta 2.500,00 MT
- AND o saldo da conta B diminui 2.500,00 MT

#### Scenario: Edição para conta arquivada
- GIVEN um movimento existente
- WHEN o utilizador tenta associá-lo a uma conta arquivada
- THEN a alteração é recusada
- AND o movimento permanece na conta original

### Requirement: Eliminação de movimento
O sistema DEVE (MUST) permitir eliminar um movimento mediante confirmação explícita, repondo o
saldo da conta no valor que teria sem esse movimento.

#### Scenario: Eliminação confirmada
- GIVEN uma despesa de 2.500,00 MT numa conta com saldo 7.500,00 MT
- WHEN o utilizador elimina o movimento e confirma
- THEN o movimento deixa de constar da listagem
- AND o saldo da conta volta a 10.000,00 MT

#### Scenario: Eliminação cancelada
- GIVEN o pedido de eliminação de um movimento
- WHEN o utilizador cancela a confirmação
- THEN o movimento mantém-se
- AND o saldo não se altera

### Requirement: Transferência entre contas
O sistema DEVE (MUST) permitir transferir um montante entre duas contas activas, sem que a
operação seja contabilizada como receita nem como despesa.

#### Scenario: Transferência entre contas próprias
- GIVEN a conta A com 40.000,00 MT e a conta B com 5.000,00 MT
- WHEN o utilizador transfere 10.000,00 MT de A para B
- THEN a conta A fica com 30.000,00 MT
- AND a conta B fica com 15.000,00 MT
- AND o saldo agregado mantém-se inalterado

#### Scenario: Transferência não entra nos totais de receita e despesa
- GIVEN um mês sem quaisquer movimentos
- WHEN é feita uma transferência de 10.000,00 MT entre duas contas
- THEN o total de despesas do mês é 0,00 MT
- AND o total de receitas do mês é 0,00 MT

#### Scenario: Origem e destino iguais
- GIVEN o formulário de transferência
- WHEN o utilizador escolhe a mesma conta como origem e destino
- THEN a transferência não é registada
- AND é apresentada a indicação de que as contas têm de ser diferentes

#### Scenario: Eliminação de transferência
- GIVEN uma transferência registada entre as contas A e B
- WHEN o utilizador elimina a transferência
- THEN os dois lançamentos são eliminados em conjunto
- AND ambos os saldos voltam ao valor anterior à transferência

#### Scenario: Falha a meio do registo
- GIVEN uma transferência em curso
- WHEN a escrita do segundo lançamento falha
- THEN nenhum dos dois lançamentos é gravado
- AND os saldos das duas contas permanecem inalterados

### Requirement: Listagem de movimentos
O sistema DEVE (MUST) apresentar os movimentos de uma conta por ordem decrescente de data,
identificando montante, tipo, data e descrição de cada um.

#### Scenario: Conta com movimentos
- GIVEN uma conta com movimentos em três datas distintas
- WHEN o utilizador abre a conta
- THEN os movimentos aparecem do mais recente para o mais antigo

#### Scenario: Conta sem movimentos
- GIVEN uma conta acabada de criar
- WHEN o utilizador a abre
- THEN é apresentado o estado vazio com o convite a registar o primeiro movimento

#### Scenario: Movimentos na mesma data
- GIVEN dois movimentos com a mesma data
- WHEN a listagem é apresentada
- THEN aparece primeiro o registado mais recentemente

### Requirement: Moeda do movimento igual à da conta
O sistema NÃO DEVE (MUST NOT) registar movimentos em moeda diferente da moeda da conta a que
pertencem.

#### Scenario: Movimento herda a moeda da conta
- GIVEN uma conta em MZN
- WHEN é registado um movimento nessa conta
- THEN o movimento fica em MZN
- AND a moeda não é pedida ao utilizador

#### Scenario: Movimento em moeda divergente
- GIVEN uma tentativa de registo de movimento em USD numa conta em MZN
- WHEN a operação é executada
- THEN o movimento não é registado
- AND é devolvido o erro de moeda incompatível
