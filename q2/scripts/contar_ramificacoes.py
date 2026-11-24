#!/usr/bin/env python3
"""Conta pontos de ramificação sobre o provedor no código do cenário da Q2.

Uma ramificação é uma linha com estrutura condicional (if, else, switch, case, ternário,
while, for, filter, equals) que menciona o provedor (o tipo Provider, getProvider,
PAGBANK, MERCADO_PAGO, RECURRENCE_PROVIDER ou os nomes pagbank/mercadopago). Comentários
são ignorados. Menções sem condicional (o nome do provedor gravado no registro, por exemplo)
são listadas para conferência. O carregamento de fixtures (Fixtures.java) é listado à parte, como dado de
ambiente de teste, e não conta na métrica (protocolo, seção "Métricas").

Uso: python3 scripts/contar_ramificacoes.py   (a partir de q2/; grava resultados/ramificacoes.txt)
"""
import datetime
import pathlib
import re
import sys

RAIZ = pathlib.Path(__file__).resolve().parent.parent
FONTES = RAIZ / "cenario" / "src" / "main" / "java" / "avaliacao"
SAIDA = RAIZ / "resultados" / "ramificacoes.txt"
CARREGAMENTO_DE_FIXTURES = {"Fixtures.java"}

PROVEDOR = re.compile(
    r"\bProvider\b|getProvider|PAGBANK|MERCADO_PAGO|RECURRENCE_PROVIDER|VARIAVEL_PROVEDOR|\bprovedor\b"
    r"|fixtures\.nome\(|pag_?bank|mercado_?pago",
    re.IGNORECASE)
CONDICIONAL = re.compile(r"\bif\s*\(|\belse\b|\bswitch\b|\bcase\b|\?|\bwhile\s*\(|\bfor\s*\(|\.filter\(|\.equals")


def sem_comentarios(codigo: str) -> list[str]:
    """Troca comentários por espaços, preservando as quebras de linha (e a numeração)."""
    def limpar(m: re.Match) -> str:
        return re.sub(r"[^\n]", " ", m.group(0))
    codigo = re.sub(r"/\*.*?\*/", limpar, codigo, flags=re.DOTALL)
    codigo = re.sub(r"//[^\n]*", limpar, codigo)
    return codigo.split("\n")


def main() -> int:
    arquivos = sorted(FONTES.glob("*.java"))
    ramificacoes, mencoes, fixtures = [], [], []
    for arquivo in arquivos:
        for n, linha in enumerate(sem_comentarios(arquivo.read_text(encoding="utf-8")), start=1):
            if not PROVEDOR.search(linha):
                continue
            registro = f"{arquivo.name}:{n}: {linha.strip()}"
            if arquivo.name in CARREGAMENTO_DE_FIXTURES:
                fixtures.append(registro)
            elif CONDICIONAL.search(linha):
                ramificacoes.append(registro)
            else:
                mencoes.append(registro)

    linhas = [
        "Ramificações sobre o provedor no cenário da Q2",
        f"data: {datetime.datetime.now().astimezone().isoformat(timespec='seconds')}",
        f"arquivos analisados ({len(arquivos)}): " + ", ".join(a.name for a in arquivos),
        "",
        f"ramificações sobre o provedor no fluxo: {len(ramificacoes)}",
        *[f"  {r}" for r in ramificacoes],
        "",
        f"outras menções ao provedor no fluxo, sem condicional ({len(mencoes)}):",
        *[f"  {m}" for m in mencoes],
        "",
        "carregamento de fixtures (dado de ambiente de teste, fora da métrica):",
        *[f"  {f}" for f in fixtures],
        "",
    ]
    SAIDA.parent.mkdir(parents=True, exist_ok=True)
    SAIDA.write_text("\n".join(linhas), encoding="utf-8")
    print("\n".join(linhas))
    return 1 if ramificacoes else 0


if __name__ == "__main__":
    sys.exit(main())
