# Avaliação do recurrence-payment-sdk

Artefatos das duas avaliações do TCC sobre o `recurrence-payment-sdk`, uma biblioteca
Java que coloca o PagBank e o Mercado Pago atrás de um modelo canônico de pagamentos
recorrentes.

| Questão | Pergunta | Pasta |
|---|---|---|
| Q1 | O modelo canônico cobre as operações comuns de recorrência, de forma consistente com os critérios definidos e sem perda na representação dos dados? | [`q1/`](q1/) |
| Q2 | Em que grau as operações da biblioteca são portáveis entre os provedores apenas com a troca de configuração, e a observação confirma a análise da Q1? | [`q2/`](q2/) |

## Versão avaliada

- Repositório: `recurrence-payment-sdk`, branch `modelo-canonico`.
- Tag: `v0.0.1-pre-avaliacao`.

Os arquivos citados como evidência (`arquivo:linha`) são relativos a
`lib/src/main/java/com/recurrence/` nesse commit, salvo indicação contrária.

## Estrutura

```
q1/                         avaliação analítica (sem chamadas aos sandboxes)
  resultados/rastreabilidade-ida.csv   operações dos provedores -> contrato
  resultados/rastreabilidade-volta.csv operações do contrato -> operações dos provedores
  resultados/fidelidade-campos.csv     conversão de cada campo canônico, por provedor e direção
  scripts/metricas.py       recalcula as métricas a partir dos CSVs
  violacoes.md              violações dos critérios, com evidência e decisão
  metricas.md               números da Q1, com a conta de cada um
  README.md                 procedimento, definições e como reproduzir as métricas
q2/                         avaliação de portabilidade nos sandboxes (ver q2/README.md)
  protocolo.md              protocolo da Q2, registrado antes da primeira execução
  previsoes.csv             classe prevista para os 24 casos da Q2, registrada antes da execução
  cenario/                  projeto Gradle do cenário único (só a API pública da biblioteca)
  scripts/                  contagem de ramificações e consolidação
  resultados/               registros das execuções, isolamento e ramificações
  consolidado.csv           classe por execução e final de cada caso, com a previsão
  metricas.csv              falhas silenciosas, instáveis, concordância, isolamento e ramificações
  discordancias.md          explicação técnica de cada discordância entre previsto e observado
scripts/
  gerar_tabelas.py          gera as tabelas de resultado em CSV a partir dos artefatos da Q1 e da Q2
  resultados/               fidelidade, execucoes, consolidado, matriz, resumo e confusao (.csv)
```

## Protocolo

O protocolo das duas avaliações está no texto do TCC (cap. 4). As previsões da Q2
(`q2/previsoes.csv`) são feitas só com a análise da Q1 e entram num commit próprio,
anterior a qualquer execução nos *sandboxes*. A data desse commit é a evidência de que a
previsão veio antes da observação; correções posteriores entram em commits novos, com o
motivo na mensagem.
