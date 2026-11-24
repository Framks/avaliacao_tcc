#!/usr/bin/env bash
# Cenário da Q2. Uso (a partir de q2/cenario/):
#   ./run.sh preparar                 clona a tag avaliada da biblioteca em .sdk/
#   ./run.sh verificar                ArchUnit (resultados/isolamento.txt) e ramificações (resultados/ramificacoes.txt)
#   ./run.sh <PAGBANK|MERCADO_PAGO> <n>   execução n (1, 2 ou 3) no provedor; grava resultados/execucao-<n>-<provedor>-<data>.csv
#
# As credenciais vêm do ambiente (RECURRENCE_PAGBANK_TOKEN, RECURRENCE_MERCADO_PAGO_TOKEN,
# RECURRENCE_MERCADO_PAGO_BACK_URL ...). Este script nunca lê nem imprime os valores.
set -euo pipefail
cd "$(dirname "$0")"

TAG="v0.0.1-pre-avaliacao"
COMMIT="47c89c746334e92d56acb67725018fa4025fb355"   # protocolo, seção 1
SDK_REPO="${SDK_REPO:-../../../recurrence-payment-sdk}"

preparar() {
  if [ ! -d .sdk ]; then
    git clone --quiet --branch "$TAG" "$SDK_REPO" .sdk 2>/dev/null
  fi
  local atual
  atual="$(git -C .sdk rev-parse HEAD)"
  if [ "$atual" != "$COMMIT" ]; then
    echo "A biblioteca em .sdk/ está em $atual, mas o protocolo fixa $COMMIT ($TAG)." >&2
    echo "Apague .sdk/ e rode ./run.sh preparar de novo." >&2
    exit 1
  fi
}

case "${1:-}" in
  preparar)
    preparar
    echo "Biblioteca em .sdk/: $TAG ($COMMIT)"
    ;;
  verificar)
    preparar
    ./gradlew test --rerun --console=plain
    python3 ../scripts/contar_ramificacoes.py
    ;;
  PAGBANK|MERCADO_PAGO)
    n="${2:-}"
    if [[ ! "$n" =~ ^[1-9][0-9]*$ ]]; then
      echo "Informe o número da execução: ./run.sh $1 <1|2|3>" >&2
      exit 2
    fi
    preparar
    nome="$(echo "$1" | tr 'A-Z' 'a-z' | tr -d '_')"
    if ls ../resultados/execucao-*-"$nome"-"$(date +%F)".csv >/dev/null 2>&1; then
      echo "Já existe uma execução de $1 hoje; o protocolo pede dias diferentes. Nada foi executado." >&2
      exit 2
    fi
    ./gradlew installDist --quiet --console=plain
    RECURRENCE_PROVIDER="$1" Q2_VERSAO_SDK="$COMMIT" build/install/cenario-q2/bin/cenario-q2 "$n"
    ;;
  *)
    sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'
    exit 2
    ;;
esac
