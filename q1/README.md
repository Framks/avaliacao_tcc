# Q1: avaliação analítica do modelo canônico

**Questão:** o modelo canônico cobre as operações comuns de recorrência, de forma
consistente com os critérios definidos e sem perda na representação dos dados?

**Versão avaliada:** `recurrence-payment-sdk` `v0.0.1-pre-avaliacao`. A Q1 é
só análise de documentos e código; nada foi executado contra os *sandboxes*.

## Insumos

- `docs/operacoes.csv` do SDK: 44 operações dos dois provedores, classificadas como
  *direta*, *indireta* ou *específica*.
- `docs/criterios.md` do SDK: 5 critérios.
- O código: o pacote `com.recurrence.contract` e os `mapper/`, `validator/` e `service/`
  dos dois adaptadores.

## Procedimento

1. **Rastreabilidade de ida** (`rastreabilidade-ida.csv`): uma linha por operação do
   levantamento. `id_csv` é o número da linha de dados do `operacoes.csv`: 1 é a
   primeira linha depois do cabeçalho, ou seja, `id_csv` = número da linha no arquivo
   − 1. Toda operação fora do contrato cita o critério que a exclui. Nas incluídas,
   `criterio_decisivo` = 1 (intenção equivalente nos dois provedores).
2. **Rastreabilidade de volta** (`rastreabilidade-volta.csv`): uma linha por método
   abstrato das 4 interfaces de serviço (19), apontando a(s) linha(s) do levantamento.
3. **Conformidade** (`violacoes.md`): os 5 critérios  aplicados a cada
   tipo público do contrato. A regra de contagem e os candidatos descartados estão no
   próprio arquivo.
4. **Fidelidade** (`fidelidade-campos.csv`): uma linha por campo canônico × provedor ×
   direção, com a evidência no mapper.
5. **Métricas** (`metricas.md`), calculadas pelo script.
6. **Previsões da Q2** (`../q2/previsoes.csv`), derivadas desta análise.

## Classes de fidelidade

| Classe | Definição operacional |
|---|---|
| `sem_perda` | O provedor tem campo correspondente e a conversão preserva o valor em todo o domínio que o contrato aceita (pedido) ou que o provedor devolve nos casos conhecidos (resposta). Uma conversão de unidade com o mesmo significado (ex.: `YEAR` → `MONTH × 12`) é sem perda. |
| `com_perda` | Há campo correspondente, mas a conversão perde informação: dois ou mais valores do provedor viram um só valor canônico; hora descartada; texto normalizado; valor derivado de outro campo; ou um valor aceito no contrato é recusado pelo provedor. |
| `sem_equivalente` | O provedor não tem campo correspondente naquela direção: o campo canônico nunca é enviado (pedido) ou sempre volta `null`/vazio (resposta). |

## Como reproduzir

```bash
python3 q1/scripts/metricas.py
```

O script lê os CSVs e a tabela "Resumo" de `violacoes.md` e imprime cada número com a
conta. Ele usa só a biblioteca padrão do Python 3.
