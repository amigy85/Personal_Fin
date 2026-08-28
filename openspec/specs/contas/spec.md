# Contas

## Purpose

Gere as contas financeiras do utilizador — criação, edição, arquivo e reactivação — e o
saldo derivado de cada conta e do total agregado das contas activas.

## Requirements

### Requirement: Criação de conta financeira
O sistema DEVE (MUST) permitir criar uma conta com nome, tipo e saldo inicial, ficando a conta
imediatamente disponível para consulta e para receber movimentos.

#### Scenario: Criação com dados válidos
- GIVEN a aplicação sem contas
- WHEN o utilizador cria uma conta com nome "Salário BCI", tipo `BANK` e saldo inicial 40.000,00 MT
- THEN a conta passa a constar da lista de contas activas
- AND o saldo apresentado dessa conta é 40.000,00 MT

#### Scenario: Nome vazio ou só espaços
- GIVEN o formulário de criação de conta
- WHEN o utilizador submete um nome vazio ou composto apenas por espaços
- THEN a conta não é criada
- AND é apresentada a indicação de que o nome é obrigatório

#### Scenario: Nome repetido
- GIVEN uma conta activa chamada "M-Pesa"
- WHEN o utilizador cria outra conta com o nome "M-Pesa"
- THEN a conta não é criada
- AND é apresentada a indicação de que já existe uma conta com esse nome

#### Scenario: Saldo inicial omitido
- GIVEN o formulário de criação de conta
- WHEN o utilizador não indica saldo inicial
- THEN a conta é criada com saldo inicial 0,00 MT

### Requirement: Tipos de conta suportados
O sistema DEVE (MUST) suportar exactamente os tipos `BANK`, `M_PESA`, `CASH`, `CARD` e `OTHER`,
e NÃO DEVE (MUST NOT) aceitar qualquer outro valor de tipo.

#### Scenario: Um utilizador com as suas realidades financeiras
- GIVEN a aplicação sem contas
- WHEN o utilizador cria uma conta de cada um dos cinco tipos suportados
- THEN as cinco contas constam da lista, cada uma identificada com o seu tipo

#### Scenario: Tipo desconhecido lido da base de dados
- GIVEN um registo de conta cujo tipo não corresponde a nenhum dos valores suportados
- WHEN a lista de contas é carregada
- THEN a conta é apresentada com o tipo `OTHER`
- AND a leitura da lista não falha

### Requirement: Saldo inicial negativo restrito a cartão
O sistema NÃO DEVE (MUST NOT) aceitar saldo inicial negativo em contas dos tipos `BANK`, `M_PESA`,
`CASH` e `OTHER`.

#### Scenario: Saldo negativo em conta de cartão
- GIVEN o formulário de criação de conta
- WHEN o utilizador cria uma conta de tipo `CARD` com saldo inicial −12.000,00 MT
- THEN a conta é criada com saldo −12.000,00 MT

#### Scenario: Saldo negativo em conta de dinheiro
- GIVEN o formulário de criação de conta
- WHEN o utilizador cria uma conta de tipo `CASH` com saldo inicial −500,00 MT
- THEN a conta não é criada
- AND é apresentada a indicação de que o saldo inicial não pode ser negativo neste tipo de conta

### Requirement: Edição de conta sem alteração de saldo
O sistema DEVE (MUST) permitir alterar o nome e o tipo de uma conta existente, mantendo
inalterados o saldo e o histórico de movimentos.

#### Scenario: Renomear conta com movimentos
- GIVEN uma conta "M-Pesa" com saldo 8.750,00 MT e movimentos confirmados
- WHEN o utilizador altera o nome para "M-Pesa pessoal"
- THEN o nome apresentado passa a ser "M-Pesa pessoal"
- AND o saldo continua a ser 8.750,00 MT
- AND todos os movimentos continuam associados à conta

#### Scenario: Tentativa de alterar saldo pela edição
- GIVEN uma conta com movimentos confirmados
- WHEN o ecrã de edição é aberto
- THEN o saldo inicial não é editável
- AND é indicado que o saldo se corrige através de um movimento de ajuste

### Requirement: Arquivo de conta
O sistema DEVE (MUST) permitir arquivar uma conta, passando esta a não aceitar novos movimentos e
a ser excluída do saldo agregado, mantendo todo o histórico consultável.

#### Scenario: Arquivar conta sem saldo
- GIVEN uma conta activa com saldo 0,00 MT
- WHEN o utilizador a arquiva
- THEN a conta deixa de constar da lista de contas activas
- AND o saldo agregado não se altera
- AND os movimentos históricos dessa conta continuam consultáveis

#### Scenario: Arquivar conta com saldo diferente de zero
- GIVEN uma conta activa com saldo 8.750,00 MT
- WHEN o utilizador pede para a arquivar
- THEN é pedida confirmação explícita, indicando que 8.750,00 MT deixarão de contar para o total
- AND a conta só é arquivada após essa confirmação

#### Scenario: Movimento sobre conta arquivada
- GIVEN uma conta arquivada
- WHEN é tentado o registo de um movimento nessa conta
- THEN o movimento é rejeitado
- AND o saldo da conta arquivada permanece inalterado

#### Scenario: Reactivar conta arquivada
- GIVEN uma conta arquivada com saldo 8.750,00 MT
- WHEN o utilizador a reactiva
- THEN a conta volta a constar da lista de contas activas
- AND os seus 8.750,00 MT voltam a contar para o saldo agregado

### Requirement: Protecção do histórico na eliminação
O sistema NÃO DEVE (MUST NOT) eliminar definitivamente uma conta que tenha movimentos associados.

#### Scenario: Eliminar conta com movimentos
- GIVEN uma conta com pelo menos um movimento
- WHEN o utilizador pede a eliminação da conta
- THEN a conta não é eliminada
- AND é oferecida a alternativa de a arquivar

#### Scenario: Eliminar conta sem movimentos
- GIVEN uma conta sem qualquer movimento
- WHEN o utilizador pede a eliminação da conta e confirma
- THEN a conta é eliminada
- AND deixa de constar de qualquer listagem

### Requirement: Cálculo do saldo de uma conta
O sistema DEVE (MUST) calcular o saldo de uma conta como o saldo inicial acrescido do efeito de
todos os movimentos com estado confirmado, ignorando movimentos pendentes ou ignorados.

#### Scenario: Conta sem movimentos
- GIVEN uma conta criada com saldo inicial 40.000,00 MT e sem movimentos
- WHEN o saldo é consultado
- THEN o saldo é 40.000,00 MT

#### Scenario: Conta com receitas e despesas confirmadas
- GIVEN uma conta com saldo inicial 40.000,00 MT
- AND uma receita confirmada de 85.000,00 MT
- AND despesas confirmadas de 20.000,00 MT e 8.000,00 MT
- WHEN o saldo é consultado
- THEN o saldo é 97.000,00 MT

#### Scenario: Movimentos pendentes não afectam o saldo
- GIVEN uma conta com saldo 40.000,00 MT
- AND um movimento de despesa de 2.500,00 MT em estado pendente
- WHEN o saldo é consultado
- THEN o saldo continua a ser 40.000,00 MT
- AND o valor pendente é apresentado separadamente do saldo

#### Scenario: Confirmação de movimento pendente
- GIVEN o cenário anterior
- WHEN o movimento pendente de 2.500,00 MT é confirmado
- THEN o saldo passa a 37.500,00 MT

### Requirement: Saldo agregado das contas activas
O sistema DEVE (MUST) apresentar a soma dos saldos de todas as contas activas como um único
valor na moeda base.

#### Scenario: Várias contas activas
- GIVEN contas activas com saldos 40.000,00 MT, 8.750,00 MT e 1.200,00 MT
- WHEN o saldo agregado é consultado
- THEN o valor apresentado é 49.950,00 MT

#### Scenario: Nenhuma conta criada
- GIVEN a aplicação sem contas
- WHEN o saldo agregado é consultado
- THEN o valor apresentado é 0,00 MT
- AND é apresentado o convite a criar a primeira conta

#### Scenario: Contas arquivadas excluídas do total
- GIVEN uma conta activa com 40.000,00 MT e uma conta arquivada com 8.750,00 MT
- WHEN o saldo agregado é consultado
- THEN o valor apresentado é 40.000,00 MT

#### Scenario: Saldo negativo de cartão reduz o total
- GIVEN uma conta activa `BANK` com 40.000,00 MT e uma conta activa `CARD` com −12.000,00 MT
- WHEN o saldo agregado é consultado
- THEN o valor apresentado é 28.000,00 MT

### Requirement: Precisão monetária exacta
O sistema NÃO DEVE (MUST NOT) representar valores monetários em vírgula flutuante, armazenando e
calculando todos os montantes em unidades inteiras mínimas da moeda.

#### Scenario: Persistência sem perda
- GIVEN uma conta criada com saldo inicial 2.500,55 MT
- WHEN a aplicação é reiniciada e o saldo é lido
- THEN o valor é exactamente 2.500,55 MT

#### Scenario: Soma de valores fraccionários
- GIVEN uma conta com saldo inicial 0,00 MT
- AND três despesas confirmadas de 0,10 MT, 0,20 MT e 0,30 MT
- WHEN o saldo é consultado
- THEN o saldo é exactamente −0,60 MT

#### Scenario: Formatação para apresentação
- GIVEN um saldo de 49.950,00 MT
- WHEN é apresentado na interface
- THEN aparece com separador de milhares, duas casas decimais e o símbolo MT

### Requirement: Moeda única no MVP
O sistema DEVE (MUST) registar a moeda de cada conta, e NÃO DEVE (MUST NOT) permitir criar contas em moeda
diferente de MZN enquanto não existir suporte multi-moeda.

#### Scenario: Conta criada com a moeda base
- GIVEN o formulário de criação de conta
- WHEN o utilizador cria uma conta sem escolher moeda
- THEN a conta é criada com moeda MZN
- AND a moeda não é apresentada como campo editável

#### Scenario: Conta em moeda estrangeira recusada
- GIVEN uma tentativa de criação de conta com moeda USD
- WHEN a operação é executada
- THEN a conta não é criada
- AND é devolvido o erro de moeda não suportada

#### Scenario: Agregação apenas de contas na mesma moeda
- GIVEN contas activas, todas em MZN
- WHEN o saldo agregado é consultado
- THEN o total é apresentado em MZN sem qualquer conversão cambial

### Requirement: Funcionamento sem ligação à Internet
O sistema DEVE (MUST) permitir criar, editar, arquivar e consultar contas e saldos sem qualquer
ligação de rede.

#### Scenario: Utilização completa em modo avião
- GIVEN um dispositivo em modo avião e uma instalação limpa da aplicação
- WHEN o utilizador cria três contas, edita uma e consulta o saldo agregado
- THEN todas as operações concluem com sucesso
- AND nenhum pedido de rede é efectuado pela aplicação

#### Scenario: Persistência entre sessões
- GIVEN contas criadas offline
- WHEN a aplicação é terminada e reaberta
- THEN as contas e os saldos permanecem exactamente como estavam
