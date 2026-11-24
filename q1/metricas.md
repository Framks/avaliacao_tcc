# Q1: métricas

Calculadas por `scripts/metricas.py` a partir de `rastreabilidade-ida.csv`,
`rastreabilidade-volta.csv`, `fidelidade-campos.csv` e da tabela "Resumo" de
`violacoes.md`. Versão do SDK: `v0.0.1-pre-avaliacao`.

## 1. Cobertura do contrato

| Equivalência | Operações | No contrato | Cobertura |
|---|---|---|---|
| direta | 11 | 10 | 10/11 = 90,9% |
| indireta | 11 | 11 | 11/11 = 100% |
| **direta + indireta** | **22** | **21** | **21/22 = 95,5%** |
| específica | 22 | 0 |  |

As 23 operações fora do contrato estão justificadas: 22 pelo critério 1 (as específicas)
e 1 pelo critério 3 (webhooks).

## 2. Rastreabilidade

| Medida | Conta | Valor |
|---|---|---|
| Operações do contrato com origem no CSV | 19/19 | **100%** |

Um método do contrato cobre mais de uma linha: `SubscriptionService.update` cobre o
valor (18), o meio de pagamento (14) e a troca de plano (22).

## 3. Violações dos critérios

**Total: 12.**

Por critério principal (V5 e V6 contam também para a regra de simplicidade):

| Critério | Violações | Quais |
|---|---|---|
| 1 | 5 | V1, V2, V3, V5, V6 |
| 2 | 2 | V4, V7 |
| 3 | 3 | V8, V10, V11 |
| 4 | 2 | V9, V12 |
| 5 | 0 | |

Por Classificação:

| Classificação | Violações | Quais |
|---|---|---|
| Exceção justificada | 1 | V1 (`backUrl`) |
| Limitação | 11 | V2–V12 |

## 4. Fidelidade dos campos

A unidade é campo canônico × provedor × direção: **160 linhas**, 80 por provedor (38 de
pedido e 42 de resposta).

| Provedor | Direção | Sem perda | Com perda | Sem equivalente |
|---|---|---|---|---|
| PagBank | pedido | 34/38 = 89,5% | 3/38 = 7,9% | 1/38 = 2,6% |
| PagBank | resposta | 35/42 = 83,3% | 6/42 = 14,3% | 1/42 = 2,4% |
| **PagBank** | **total** | **69/80 = 86,2%** | **9/80 = 11,2%** | **2/80 = 2,5%** |
| Mercado Pago | pedido | 32/38 = 84,2% | 3/38 = 7,9% | 3/38 = 7,9% |
| Mercado Pago | resposta | 24/42 = 57,1% | 13/42 = 31,0% | 5/42 = 11,9% |
| **Mercado Pago** | **total** | **56/80 = 70,0%** | **16/80 = 20,0%** | **8/80 = 10,0%** |


### Classes de fidelidade

| Classe | Definição operacional |
|---|---|
| `sem_perda` | O provedor tem campo correspondente e a conversão preserva o valor em todo o domínio que o contrato aceita (pedido) ou que o provedor devolve nos casos conhecidos (resposta). Uma conversão de unidade com o mesmo significado (ex.: `YEAR` → `MONTH × 12`) é sem perda. |
| `com_perda` | Há campo correspondente, mas a conversão perde informação: dois ou mais valores do provedor viram um só valor canônico; hora descartada; texto normalizado; valor derivado de outro campo; ou um valor aceito no contrato é recusado pelo provedor. |
| `sem_equivalente` | O provedor não tem campo correspondente naquela direção: o campo canônico nunca é enviado (pedido) ou sempre volta `null`/vazio (resposta). |
