#!/usr/bin/env python3
"""Gera as tabelas de resultado da avaliação em CSV, a partir dos artefatos deste repositório.

Entradas:
  q1/resultados/fidelidade-campos.csv, q2/consolidado.csv, q2/protocolo.md, q2/resultados/execucao-*.csv
Saídas (em scripts/resultados/):
  fidelidade.csv   fidelidade de cada campo canônico, por provedor e direção
  execucoes.csv    execuções da Q2
  consolidado.csv  classe prevista, classe por execução e classe final, por caso
  matriz.csv       classe final de cada caso, por provedor
  resumo.csv       número e percentual de casos em cada classe, por provedor
  confusao.csv     classe prevista × classe observada

Uso: python3 scripts/gerar_tabelas.py
"""
import csv
import pathlib
import re
from collections import Counter

RAIZ = pathlib.Path(__file__).resolve().parent.parent
SAIDA = pathlib.Path(__file__).resolve().parent / "resultados"
PROVEDORES = [("PAGBANK", "pagbank"), ("MERCADO_PAGO", "mercado_pago")]
CLASSES = ["portavel", "portavel_com_condicao", "recusada", "falha", "falha_silenciosa",
           "nao_executado", "instavel", "pendente"]


def ler_csv(caminho: pathlib.Path):
    with caminho.open(encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def escrever(nome: str, cabecalho, linhas):
    SAIDA.mkdir(parents=True, exist_ok=True)
    caminho = SAIDA / nome
    with caminho.open("w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(cabecalho)
        w.writerows(linhas)
    print(f"gravado: {caminho.relative_to(RAIZ)}")


def operacoes_do_protocolo():
    """Nome de cada caso, da tabela 'Casos e oráculo' do protocolo."""
    nomes = {}
    for linha in (RAIZ / "q2" / "protocolo.md").read_text(encoding="utf-8").splitlines():
        m = re.match(r"\| (\d+) \| ([^|]+) \|", linha)
        if m:
            nomes[int(m.group(1))] = m.group(2).strip()
    return nomes


def dados_q2():
    por_caso = {}
    for l in ler_csv(RAIZ / "q2" / "consolidado.csv"):
        por_caso.setdefault(int(l["caso"]), {})[l["provedor"]] = l
    return por_caso


def fidelidade():
    linhas = [[f'{l["tipo"]}.{l["campo"]}', l["provedor"], l["direcao"], l["campo_provedor"],
               l["classe"], l["observacao"]]
              for l in ler_csv(RAIZ / "q1" / "resultados" / "fidelidade-campos.csv")]
    escrever("fidelidade.csv",
             ["campo_canonico", "provedor", "direcao", "campo_provedor", "classe", "observacao"], linhas)


def execucoes():
    linhas = []
    for arquivo in sorted((RAIZ / "q2" / "resultados").glob("execucao-*.csv")):
        registro = ler_csv(arquivo)
        if registro:
            l = registro[0]
            linhas.append([l["provedor"], int(l["execucao"]), l["data"], l["versao_sdk"], arquivo.name])
    ordem = {p: i for i, (p, _) in enumerate(PROVEDORES)}
    linhas.sort(key=lambda l: (ordem.get(l[0], 99), l[1]))
    escrever("execucoes.csv", ["provedor", "execucao", "inicio", "versao_sdk", "arquivo"], linhas)


def consolidado(por_caso, nomes):
    cabecalho = ["caso", "operacao"]
    for _, sufixo in PROVEDORES:
        cabecalho += [f"{sufixo}_previsto", f"{sufixo}_execucao_1", f"{sufixo}_execucao_2",
                      f"{sufixo}_execucao_3", f"{sufixo}_final"]
    linhas = []
    for caso in sorted(por_caso):
        linha = [caso, nomes[caso]]
        for provedor, _ in PROVEDORES:
            l = por_caso[caso][provedor]
            linha += [l["previsto"], l["execucao_1"], l["execucao_2"], l["execucao_3"], l["classe_final"]]
        linhas.append(linha)
    escrever("consolidado.csv", cabecalho, linhas)


def matriz(por_caso, nomes):
    linhas = [[caso, nomes[caso]] + [por_caso[caso][p]["classe_final"] for p, _ in PROVEDORES]
              for caso in sorted(por_caso)]
    escrever("matriz.csv", ["caso", "operacao"] + [s for _, s in PROVEDORES], linhas)


def resumo(por_caso):
    contagem = {p: Counter(por_caso[c][p]["classe_final"] for c in por_caso) for p, _ in PROVEDORES}
    total = len(por_caso)
    linhas = []
    for classe in CLASSES:
        if classe in ("nao_executado", "instavel", "pendente") and not any(contagem[p][classe] for p, _ in PROVEDORES):
            continue
        linha = [classe]
        for p, _ in PROVEDORES:
            linha += [contagem[p][classe], f"{100 * contagem[p][classe] / total:.1f}"]
        linhas.append(linha)
    linhas.append(["total"] + [v for _ in PROVEDORES for v in (total, "100.0")])
    cabecalho = ["classe"] + [c for _, s in PROVEDORES for c in (s, f"{s}_pct")]
    escrever("resumo.csv", cabecalho, linhas)


def confusao(por_caso):
    pares = [(por_caso[c][p]["previsto"], por_caso[c][p]["classe_final"]) for c in por_caso for p, _ in PROVEDORES]
    previstas = [c for c in CLASSES if any(p == c for p, _ in pares)]
    observadas = [c for c in CLASSES if any(o == c for _, o in pares)]
    linhas = []
    for prev in previstas:
        valores = [sum(1 for p, o in pares if p == prev and o == obs) for obs in observadas]
        linhas.append([prev] + valores + [sum(valores)])
    linhas.append(["total"] + [sum(1 for _, o in pares if o == obs) for obs in observadas] + [len(pares)])
    escrever("confusao.csv", ["previsto"] + observadas + ["total"], linhas)


def main() -> int:
    nomes = operacoes_do_protocolo()
    por_caso = dados_q2()
    fidelidade()
    execucoes()
    consolidado(por_caso, nomes)
    matriz(por_caso, nomes)
    resumo(por_caso)
    confusao(por_caso)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
