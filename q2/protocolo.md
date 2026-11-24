# Q2: protocolo da avaliação de portabilidade

Cópia do Apêndice B do TCC (`projeto_overleaf/3-pos-textuais/apendices/apendice-b.tex`),
registrada em 2026-10-20, antes da primeira execução da Q2.

## 1. Versão e ambiente

- Biblioteca: tag `v0.0.1-pre-avaliacao` do `recurrence-payment-sdk` (commit
  `47c89c746334e92d56acb67725018fa4025fb355`). O commit é gravado em cada linha do registro.
- Ambiente: *sandboxes* do PagBank e do Mercado Pago, com as credenciais de teste de cada
  provedor.
- Seleção do provedor: `RECURRENCE_PROVIDER=PAGBANK` e `RECURRENCE_PROVIDER=MERCADO_PAGO`.
  Nenhuma outra diferença é permitida no código do cenário.

## 2. Dados

Um único conjunto de dados para os dois provedores:

- plano: nome, valor em reais (`BRL`), periodicidade mensal (`MONTH`, quantidade 1), sem
  período de teste;
- assinante: nome, e-mail, CPF e telefone (a união dos campos exigidos pelos dois);
- assinatura: identificador de referência único por execução, gerado a partir da data e da
  hora;
- cartão: dados do cartão de teste, com titular e CPF.

Os dados impostos por cada *sandbox* ficam na configuração do cenário (variáveis de
ambiente ou arquivo de dados por provedor), e não no código: o número do cartão de teste, o
e-mail do comprador de teste do Mercado Pago, o nome do titular que faz o pagamento ser
aprovado e as credenciais. A URL de retorno exigida pelo Mercado Pago também fica na
configuração.

## 3. Casos e oráculo

Em todos os casos o oráculo exige também que a operação termine sem exceção. Nas operações
sem retorno (inativar, ativar, suspender, reativar e cancelar), o estado é verificado por
uma consulta logo em seguida. "Itens" são os elementos da página devolvida por uma
listagem.

| # | Operação | Entrada | Oráculo |
|---|---|---|---|
| 1 | Plano: criar | dados do plano (seção 2) | `id` preenchido; `name`, `amount` (valor e moeda) e `interval` (tipo e quantidade) iguais aos enviados; `status` = `ACTIVE` |
| 2 | Plano: consultar | `id` do caso 1 | `name`, `amount`, `interval` e `status` iguais aos do caso 1 |
| 3 | Plano: listar | primeira página | itens com `id` e `status` preenchidos; número de itens não maior que o tamanho de página pedido |
| 4 | Plano: listar com filtro de estado | filtro `status` = `ACTIVE` | todos os itens com `status` = `ACTIVE` |
| 5 | Plano: atualizar | `id` do caso 1; novos `name` e `amount` | `name` e `amount` iguais aos novos valores; `interval` inalterado |
| 6 | Plano: inativar | `id` do caso 1 | consulta seguinte com `status` = `INACTIVE` |
| 7 | Plano: ativar | `id` do caso 1 | consulta seguinte com `status` = `ACTIVE` |
| 8 | Cartão: tokenizar | cartão de teste (configuração), titular e CPF | `token` preenchido |
| 9 | Assinatura: criar | plano do caso 1; referência única; assinante (seção 2); cartão do caso 8 com código de segurança | `id` preenchido; `status` = `ACTIVE`; `plan.id` igual ao do caso 1; `referenceId` igual ao enviado |
| 10 | Assinatura: consultar | `id` do caso 9 | `status` = `ACTIVE`; `plan.id` e `referenceId` iguais aos do caso 9; `amount` igual ao valor do plano após o caso 5 |
| 11 | Assinatura: listar | primeira página | itens com `id` e `status` preenchidos; número de itens não maior que o tamanho de página pedido |
| 12 | Assinatura: listar com filtro de referência | filtro `referenceId` do caso 9 | a assinatura do caso 9 está entre os itens; todos os itens com o `referenceId` pedido |
| 13 | Assinatura: listar com filtro de estado | filtro `status` = `ACTIVE` | todos os itens com `status` = `ACTIVE` |
| 14 | Assinatura: atualizar o valor | `id` do caso 9; novo `amount` | `amount` igual ao novo valor; `status` = `ACTIVE`; `plan.id` inalterado |
| 15 | Assinatura: suspender | `id` do caso 9 | consulta seguinte com `status` = `SUSPENDED` |
| 16 | Assinatura: reativar | `id` do caso 9 | consulta seguinte com `status` = `ACTIVE` |
| 17 | Assinatura: cancelar | `id` do caso 9 | consulta seguinte com `status` = `CANCELED` |
| 18 | Faturas da assinatura | `id` do caso 9 | ao menos uma fatura; `subscriptionId` das faturas igual ao do caso 9 |
| 19 | Fatura: consultar | `id` da primeira fatura do caso 18 | `status` = `PAID`; `amount` igual ao da assinatura no caso 10 |
| 20 | Pagamentos da fatura | `id` da fatura do caso 19 | ao menos um pagamento; `status` = `APPROVED` |
| 21 | Pagamento: consultar | `id` do primeiro pagamento do caso 20 | `status` = `APPROVED`; `amount` igual ao da fatura no caso 19 |
| 22 | Pagamentos: listar | primeira página | itens com `id`, `status` e `amount` preenchidos; registra-se se o pagamento do caso 21 está entre os itens |
| 23 | Pagamentos: listar em um intervalo de datas | `createdFrom` e `createdUntil` cobrindo os 30 dias anteriores à execução | todos os itens com `createdAt` dentro do intervalo; o pagamento do caso 21 está entre os itens |
| 24 | Pagamentos: listar com filtro de estado | filtro `status` = `APPROVED` | todos os itens com `status` = `APPROVED` |

## 4. Ordem de execução e espera

Os casos são executados na ordem 1 a 13, 18 a 24 e 14 a 17. As faturas e os pagamentos são
consultados antes de a assinatura ser alterada, suspensa ou cancelada, para que o valor
esperado da fatura seja o da criação. Se um caso falhar, os casos que dependem dos dados
dele são registrados como não executados.

Nos casos 18 a 20, o cenário consulta novamente a cada 10 segundos, até 90 segundos,
enquanto a fatura ou o pagamento não estiver disponível. A espera é a mesma nos dois
provedores e não depende do provedor ativo. O número de tentativas é registrado: um caso
que só atende ao oráculo depois de mais de uma tentativa é classificado como *portável com
condição* naquele provedor.

## 5. Classes

A classe é atribuída por caso e por provedor.

| Classe | Definição |
|---|---|
| Portável | Com o código e os dados comuns, o caso atende ao oráculo no provedor. |
| Portável com condição | O caso atende ao oráculo, mas exige um passo ou um comportamento extra da aplicação consumidora, como esperar a geração assíncrona da fatura, separar resultados que não pertencem ao cenário ou respeitar um limite próprio do provedor. |
| Recusada explicitamente | A biblioteca lança uma exceção documentada antes da chamada, porque o provedor não tem equivalente para o pedido (por exemplo, o filtro de assinaturas expiradas no Mercado Pago). |
| Falha | A operação lança uma exceção não prevista. |
| Falha silenciosa | A operação retorna sucesso, mas o efeito pedido não ocorreu ou o resultado não atende ao oráculo. Meta: nenhuma ocorrência. |

Uma exceção lançada pela biblioteca antes da chamada, prevista na documentação para aquele
provedor, é *recusada explicitamente*; qualquer outra exceção é *falha*; um retorno sem
exceção que não atende ao oráculo é *falha silenciosa*.

## 6. Repetições e instabilidade

O cenário é executado três vezes em cada provedor, em dias diferentes. Um caso só é
classificado em um provedor quando recebe a mesma classe nas três execuções; caso
contrário, é marcado como *instável* e discutido individualmente.

## 7. Formato do registro

Cada execução gera um CSV com uma linha por caso e as colunas:

| Coluna | Conteúdo |
|---|---|
| `data` | data e hora da execução |
| `execucao` | número da repetição (1 a 3) |
| `provedor` | `PAGBANK` ou `MERCADO_PAGO` |
| `versao_sdk` | commit da biblioteca |
| `caso`, `operacao` | número e nome do caso |
| `classe` | classe atribuída |
| `excecao` | classe da exceção e categoria de erro, quando houver |
| `campos` | campos comparados, no formato `campo=esperado\|obtido`, separados por `;` |
| `tentativas` | número de consultas até atender ao oráculo (casos 18 a 20) |
| `tempo_ms` | duração da operação, apenas para diagnóstico |
| `observacao` | texto livre |

## 8. Isolamento

Uma regra do ArchUnit, executada como teste automatizado, verifica que as classes do
cenário não dependem de nenhum pacote da biblioteca além de `com.recurrence.contract` e
`com.recurrence.exception`. Dependências da plataforma Java e do próprio cenário (leitura
da configuração e escrita do registro) são permitidas. O número de violações é registrado.

## 9. Métricas

- Número e percentual de casos em cada classe, por provedor.
- Número de falhas silenciosas.
- Número de pontos de ramificação por provedor no código do cenário, sem contar os dados
  do *sandbox* na configuração (meta: zero).
- Número de violações de isolamento.
- Matriz de confusão entre a classe prevista na Q1 (`previsoes.csv`) e a observada, com 48
  pares (24 casos × 2 provedores), o número de concordâncias e a discussão de cada
  discordância.
