# Q2: explicação das discordâncias entre previsto e observado

As classes observadas foram as mesmas nas 3 execuções de cada provedor (nenhum caso instável).

Resumo: 41 de 48 pares concordam (85,4%). Das 7 discordâncias:

| Tipo | Casos | Sentido |
|---|---|---|
| Divergência semântica não prevista pelo mapeamento estrutural | 12 (Mercado Pago) | previsto `portavel`, observado `falha_silenciosa` |
| Condição prevista que se concentrou em outro caso | 19, 20 (Mercado Pago) | previsto `portavel_com_condicao`, observado `portavel` |
| Condição prevista que o oráculo não mede | 22, 23, 24 (Mercado Pago) | previsto `portavel_com_condicao`, observado `portavel` |
| Condição prevista que o caso não atinge | 23 (PagBank) | previsto `portavel_com_condicao`, observado `portavel` |

## Caso 12, Mercado Pago: filtro de referência ignorado

- **Previsto:** `portavel` ("`referenceId` → `reference_id`/`external_reference` sem perda nos dois").
- **Observado:** `falha_silenciosa` nas 3 execuções (linha 13 de cada
  `execucao-*-mercadopago-*.csv`): a busca devolve outras assinaturas (1/12, 0/12 e 0/14 itens
  com a referência pedida) e, nas execuções 2 e 3, não traz a assinatura do caso 9.


## Casos 19 e 20, Mercado Pago: a espera ficou no caso 18

- **Previsto:** `portavel_com_condicao` (a fatura só fica `PAID`, e o pagamento só aparece,
  depois do processamento assíncrono).
- **Observado:** `portavel` nas 3 execuções, com uma tentativa (linhas 16 e 17; `espera_ms` de
  151 a 324).


## Casos 22, 23 e 24, Mercado Pago: a mistura de pagamentos não é medida pelo oráculo

- **Previsto:** `portavel_com_condicao`, porque a busca `/v1/payments/search` é da conta inteira e
  traz também pagamentos que não são de assinatura; o consumidor teria de separar os do
  cenário.
- **Observado:** `portavel` nas 3 execuções (linhas 19 a 21): todos os itens com `id`, `status` e
  `amount` preenchidos (caso 22), dentro do intervalo de datas e com o pagamento do caso 21
  presente (caso 23), todos `APPROVED` com o filtro de estado (caso 24).


## Caso 23, PagBank: o intervalo de 30 dias não atinge o limite

- **Previsto:** `portavel_com_condicao` (o PagBank filtra só pela data e aceita no máximo 90
  dias). A própria justificativa já antecipava que, com 30 dias, o caso poderia ser observado
  como portável.
- **Observado:** `portavel` nas 3 execuções (linha 20 de cada `execucao-*-pagbank-*.csv`): 15/15
  itens dentro do intervalo e o pagamento do caso 21 presente.

