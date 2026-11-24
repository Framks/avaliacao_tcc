#!/usr/bin/env python3
"""Consolida as execuções da Q2 (protocolo, seções "Repetições" e "Métricas").

Lê resultados/execucao-<n>-<provedor>-<data>.csv, previsoes.csv, resultados/isolamento.txt e
resultados/ramificacoes.txt e grava em q2/:
  consolidado.csv  classe prevista, classe por execução e classe final de cada caso, por provedor
  metricas.csv     falhas silenciosas, instáveis, concordância, isolamento e ramificações

Regras:
- um caso recebe classe num provedor só se as 3 execuções concordarem; senão é "instavel";
- com menos de 3 execuções, a classe final fica "pendente";

Uso: python3 scripts/consolidar.py [--q2 <pasta q2>]
"""
import argparse
import csv
import pathlib
import re
import statistics
from collections import defaultdict

PROVEDORES = {"PAGBANK": "previsto_pagbank", "MERCADO_PAGO": "previsto_mercadopago"}
CLASSES = ["portavel", "portavel_com_condicao", "recusada", "falha", "falha_silenciosa", "nao_executado"]
REPETICOES = 3
NOME_ARQUIVO = re.compile(r"execucao-(\d+)-([a-z]+)-(\d{4}-\d{2}-\d{2})\.csv")


def ler_execucoes(resultados: pathlib.Path):
    """{provedor: {execucao: {"arquivo", "data", "linhas": {caso: (n_linha, linha)}}}}"""
    execucoes = defaultdict(dict)
    for arquivo in sorted(resultados.glob("execucao-*.csv")):
        if not NOME_ARQUIVO.fullmatch(arquivo.name):
            continue
        with arquivo.open(encoding="utf-8", newline="") as f:
            linhas = list(csv.DictReader(f))
        if not linhas:
            continue
        provedor = linhas[0]["provedor"]
        numero = int(linhas[0]["execucao"])
        # n_linha conta o cabeçalho como linha 1, como num editor
        execucoes[provedor][numero] = {
            "arquivo": arquivo.name,
            "data": NOME_ARQUIVO.fullmatch(arquivo.name).group(3),
            "linhas": {int(l["caso"]): (i + 2, l) for i, l in enumerate(linhas)},
        }
    return execucoes


def ler_previsoes(caminho: pathlib.Path):
    with caminho.open(encoding="utf-8", newline="") as f:
        return {int(l["caso"]): l for l in csv.DictReader(f)}


def ler_numero(caminho: pathlib.Path, rotulo: str):
    if not caminho.exists():
        return None
    for linha in caminho.read_text(encoding="utf-8").splitlines():
        if linha.startswith(rotulo):
            return int(linha.split(":")[1].strip().split()[0])
    return None


def classe_final(classes):
    if len(classes) < REPETICOES:
        return "pendente"
    return classes[0] if len(set(classes)) == 1 else "instavel"


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--q2", type=pathlib.Path, default=pathlib.Path(__file__).resolve().parent.parent)
    q2 = parser.parse_args().q2
    resultados = q2 / "resultados"

    previsoes = ler_previsoes(q2 / "previsoes.csv")
    execucoes = ler_execucoes(resultados)
    isolamento = ler_numero(resultados / "isolamento.txt", "violações")
    ramificacoes = ler_numero(resultados / "ramificacoes.txt", "ramificações sobre o provedor no fluxo")

    linhas_csv = []
    for caso in sorted(previsoes):
        prev = previsoes[caso]
        for provedor, coluna in PROVEDORES.items():
            numeros = sorted(execucoes.get(provedor, {}))[:REPETICOES]
            registros = [execucoes[provedor][n]["linhas"].get(caso) for n in numeros]
            classes = [r[1]["classe"] for r in registros if r]
            final = classe_final(classes)
            tempos = [int(r[1]["tempo_ms"]) for r in registros if r and r[1]["classe"] != "nao_executado"]
            mediana = int(statistics.median(tempos)) if tempos else ""
            operacao = next((r[1]["operacao"] for r in registros if r), f'{prev["servico"]}.{prev["operacao_contrato"]}')
            previsto = prev[coluna]
            linhas_csv.append({
                "caso": caso, "operacao": operacao, "provedor": provedor, "previsto": previsto,
                **{f"execucao_{i + 1}": (classes[i] if i < len(classes) else "") for i in range(REPETICOES)},
                "classe_final": final,
                "concorda": "" if final == "pendente" else ("sim" if final == previsto else "nao"),
                "mediana_tempo_ms": mediana,
            })

    escrever(q2 / "consolidado.csv", list(linhas_csv[0].keys()), [l.values() for l in linhas_csv])

    escrever(q2 / "metricas.csv", ["metrica", "pagbank", "mercado_pago", "total"],
             metricas(linhas_csv, isolamento, ramificacoes))
    print(f"consolidado.csv e metricas.csv gravados em {q2}")
    return 0


def escrever(caminho: pathlib.Path, cabecalho, linhas):
    with caminho.open("w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(cabecalho)
        w.writerows(linhas)


def metricas(linhas, isolamento, ramificacoes):
    def contar(condicao):
        por = [sum(1 for l in linhas if l["provedor"] == p and condicao(l)) for p in PROVEDORES]
        return por + [sum(por)]

    def medido(valor):
        return "" if valor is None else valor

    return [
        ["falhas_silenciosas", *contar(lambda l: l["classe_final"] == "falha_silenciosa")],
        ["casos_instaveis", *contar(lambda l: l["classe_final"] == "instavel")],
        ["casos_pendentes", *contar(lambda l: l["classe_final"] == "pendente")],
        ["pares_avaliados", *contar(lambda l: l["concorda"] != "")],
        ["pares_concordantes", *contar(lambda l: l["concorda"] == "sim")],
        ["violacoes_isolamento", "", "", medido(isolamento)],
        ["ramificacoes_provedor", "", "", medido(ramificacoes)],
    ]


if __name__ == "__main__":
    raise SystemExit(main())
