# Q2: portabilidade nos *sandboxes*

**Pergunta:** em que grau as operações da biblioteca são portáveis entre os provedores apenas
com a troca de configuração, e a observação confirma a previsão feita na Q1?

O protocolo está em [`protocolo.md`](protocolo.md). Ele manda:
casos, oráculo, ordem, espera, classes e formato do registro vêm de lá.

## Estrutura

```
q2/
  protocolo.md              protocolo congelado antes da primeira execução
  previsoes.csv             classe prevista por caso e provedor (commit 833a2db, antes da execução)
  cenario/                  projeto Gradle do cenário (consome só a API pública da biblioteca)
    run.sh                  preparar | verificar | <PAGBANK|MERCADO_PAGO> <n>
    fixtures/               dados impostos por cada sandbox (único ponto que conhece o provedor)
    src/main/java/avaliacao/
      EvaluationScenario    fluxo único: executa, aplica o oráculo, classifica e grava o CSV
      Casos                 os 24 casos, na ordem do protocolo (1–13, 18–24, 14–17)
      Oraculo               tabela caso → campos verificados
      Dados                 dados de negócio, iguais nos dois provedores
      Fixtures              carrega fixtures/<provedor>.properties a partir de RECURRENCE_PROVIDER
    src/test/java/avaliacao/
      IsolationTest         regra ArchUnit de isolamento (+ controle negativo)
      ClassificacaoTest     regras de classificação e higienização do registro, sem rede
  scripts/
    contar_ramificacoes.py  conta condicionais sobre o provedor no fluxo
    consolidar.py           gera consolidado.csv e metricas.csv
  resultados/
    execucao-<n>-<provedor>-<AAAA-MM-DD>.csv
    isolamento.txt          saída do IsolationTest
    ramificacoes.txt        saída do contar_ramificacoes.py
  consolidado.csv           (depois das 6 execuções) classe por execução e final, previsto, tempo
  metricas.csv              (depois das 6 execuções) falhas silenciosas, instáveis, concordância, isolamento e ramificações
  discordancias.md          (depois da consolidação) explicação técnica de cada discordância
```

## Como a biblioteca entra

O cenário usa a biblioteca por *composite build* (`includeBuild(".sdk")` no
`settings.gradle.kts`). O `.sdk/` é um clone da tag `v0.0.1-pre-avaliacao` feito pelo
`run.sh`. O clone foi escolhido no
lugar de apontar para o repositório de trabalho da biblioteca porque assim o cenário compila
contra a versão exata da tag, sem arquivos locais não versionados nem alterações posteriores.
O `.sdk/` fica fora do git (`cenario/.gitignore`).

Requisitos: JDK 17 ou mais novo para rodar o Gradle (testado com o 25; o *toolchain* Java 16 é
baixado se faltar), `git` e `python3`.

## Como executar

```bash
cd q2/cenario
./run.sh verificar          # ArchUnit e contagem de ramificações

# Credenciais por variável de ambiente; o cenário só confere se existem, nunca lê o valor.
export RECURRENCE_PAGBANK_TOKEN=...            # PagBank
export RECURRENCE_MERCADO_PAGO_TOKEN=...       # Mercado Pago (token do vendedor de teste)
export RECURRENCE_MERCADO_PAGO_BACK_URL=...    # Mercado Pago

./run.sh PAGBANK 1          # execução 1 no PagBank
./run.sh MERCADO_PAGO 1     # execução 1 no Mercado Pago
```

Depois de cada dia de execução, commitar os CSVs gerados com a mensagem
`Execução <n> <provedor> <data>`.

São **3 execuções por provedor, em 3 dias diferentes** (protocolo, seção 6). O `run.sh` recusa
uma segunda execução do mesmo provedor no mesmo dia e não sobrescreve um registro existente.
Se uma execução precisar ser repetida (queda do *sandbox*, por exemplo), o registro anterior
continua no git e o motivo vai na mensagem do commit.

Quando as 6 execuções existirem:

```bash
python3 q2/scripts/consolidar.py
```

O script também roda antes disso: a consolidação sai parcial, com a classe final `pendente`.
