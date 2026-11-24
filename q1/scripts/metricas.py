"""Recalcula as métricas da Q1 a partir dos CSVs desta pasta e de violacoes.md.

Uso: python3 q1/scripts/metricas.py   (a partir da raiz do repositório)
"""

import csv
import re
from collections import Counter
from pathlib import Path

Q1 = Path(__file__).resolve().parent.parent


def read(name):
    with open(Q1 / name, encoding="utf-8") as f:
        return list(csv.DictReader(f))


def pct(part, total):
    return f"{part}/{total} = {100 * part / total:.1f}%"


ida = read("resultados/rastreabilidade-ida.csv")
volta = read("resultados/rastreabilidade-volta.csv")
campos = read("resultados/fidelidade-campos.csv")

print("## Cobertura do contrato")
print(f"operações no levantamento: {len(ida)}")
print("por equivalência:", dict(Counter(r["equivalencia"] for r in ida)))
for eq in ("direta", "indireta"):
    grupo = [r for r in ida if r["equivalencia"] == eq]
    print(
        f"{eq}: incluídas {pct(sum(r['no_contrato'] == 'sim' for r in grupo), len(grupo))}"
    )
comuns = [r for r in ida if r["equivalencia"] in ("direta", "indireta")]
print(
    f"direta + indireta: incluídas {pct(sum(r['no_contrato'] == 'sim' for r in comuns), len(comuns))}"
)
print(
    "fora do contrato por critério:",
    dict(Counter(r["criterio_decisivo"] for r in ida if r["no_contrato"] == "nao")),
)

print("\n## Rastreabilidade")
com_origem = sum(bool(r["id_csv"].strip()) for r in volta)
print(f"operações do contrato com origem no CSV: {pct(com_origem, len(volta))}")

print("\n## Violações")
texto = (Q1 / "violacoes.md").read_text(encoding="utf-8")
resumo = texto.split("## Resumo", 1)[1]
linhas = re.findall(r"^\| (V\d+) \| .*? \| (.*?) \| (.*?) \|$", resumo, re.M)
print(f"total: {len(linhas)}")
print("por critério:", dict(Counter(c for _, c, _ in linhas)))
print("por classificação:", dict(Counter(d for _, _, d in linhas)))

print("\n## Fidelidade dos campos")
for prov in ("pagbank", "mercadopago"):
    for direcao in ("request", "response", None):
        grupo = [
            r
            for r in campos
            if r["provedor"] == prov and (direcao is None or r["direcao"] == direcao)
        ]
        cont = Counter(r["classe"] for r in grupo)
        nome = direcao or "total"
        print(
            f"{prov} {nome}: "
            + "; ".join(
                f"{c} {pct(cont[c], len(grupo))}"
                for c in ("sem_perda", "com_perda", "sem_equivalente")
            )
        )
