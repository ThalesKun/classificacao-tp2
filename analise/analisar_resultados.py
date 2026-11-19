#!/usr/bin/env python3
"""
Análise dos resultados do experimento do TP2 (Grafos - ACD - UNIPAMPA).

Lê <pasta>/tempos.csv (gerado por `java -cp out app.Main experimento`) e produz em <pasta>/analise/:
  - boxplot_<algoritmo>.png/.pdf        : tempos por |V| e densidade, LA x MA (boxplots pedidos no enunciado)
  - boxplot_hipotese_<algoritmo>.png/.pdf: grupos Ɛ-LA, Ɛ-MA, Ɗ-LA, Ɗ-MA (fatores A e B) por |V|
  - memoria.png/.pdf                    : memória ocupada pelo grafo em LA e MA
  - resumo.csv e tabela_resumo.tex      : média, desvio, mediana, mín, máx por configuração (tabela pronta p/ LaTeX)
  - testes_hipotese.txt / .csv          : testes do Fator A (LA x MA) e do Fator B (Ɛ x Ɗ) + ANOVA de 2 fatores

Uso:
  python analise/analisar_resultados.py [pasta_resultados] [--esparso 0.2 0.4] [--denso 0.8 1.0] [--alfa 0.05]

Dependências: pandas, matplotlib, scipy  (pip install pandas matplotlib scipy)
"""
import argparse
import itertools
import os
import sys

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402
import numpy as np  # noqa: E402
import pandas as pd  # noqa: E402
from scipy import stats  # noqa: E402

COR = {"LA": "#2a78d6", "MA": "#eb6834"}     # azul / laranja (paleta categorial validada p/ daltonismo)
HACHURA = {"LA": "", "MA": "///"}            # textura: identidade não depende só da cor (impressão P&B)
REP_NOME = {"LA": "Lista de Adjacência (LA)", "MA": "Matriz de Adjacência (MA)"}


def estilo_eixo(ax):
    ax.grid(axis="y", color="#e4e3df", linewidth=0.8)
    ax.set_axisbelow(True)
    for s in ("top", "right"):
        ax.spines[s].set_visible(False)
    for s in ("left", "bottom"):
        ax.spines[s].set_color("#b5b4ad")
    ax.tick_params(colors="#55554f", labelsize=8)


def caixas(ax, dados, posicoes, reps, largura):
    """Desenha um boxplot por (posição, representação)."""
    for i, rep in enumerate(reps):
        pos = [p + (i - (len(reps) - 1) / 2) * largura for p in posicoes]
        bp = ax.boxplot(dados[rep], positions=pos, widths=largura * 0.85, patch_artist=True,
                        medianprops=dict(color="#1a1a19", linewidth=1.5),
                        whiskerprops=dict(color="#55554f", linewidth=1), capprops=dict(color="#55554f", linewidth=1),
                        flierprops=dict(marker="o", markersize=3, markerfacecolor="none", markeredgecolor=COR[rep]))
        for b in bp["boxes"]:
            b.set_facecolor(COR[rep])
            b.set_alpha(0.85)
            b.set_edgecolor("#ffffff")
            b.set_linewidth(1.5)
            b.set_hatch(HACHURA[rep])


def legenda(fig, reps):
    from matplotlib.patches import Patch
    hs = [Patch(facecolor=COR[r], edgecolor="white", hatch=HACHURA[r], label=REP_NOME[r]) for r in reps]
    fig.legend(handles=hs, loc="upper center", ncol=len(reps), frameon=False, fontsize=9, bbox_to_anchor=(0.5, 0.995))


def salvar(fig, base):
    fig.savefig(base + ".png", dpi=200, bbox_inches="tight")
    fig.savefig(base + ".pdf", bbox_inches="tight")
    plt.close(fig)


def boxplots_por_densidade(df, saida):
    reps = sorted(df.representacao.unique())
    for alg, da in df.groupby("algoritmo"):
        vs = sorted(da.V.unique())
        fig, axes = plt.subplots(1, len(vs), figsize=(4.2 * len(vs), 3.8), squeeze=False)
        for ax, v in zip(axes[0], vs):
            dv = da[da.V == v]
            dens = sorted(dv.densidade_nominal.unique())
            dados = {r: [dv[(dv.representacao == r) & (dv.densidade_nominal == d)].tempo_ms.values for d in dens] for r in reps}
            caixas(ax, dados, list(range(len(dens))), reps, 0.36)
            ax.set_xticks(range(len(dens)))
            rot = [f"{d:.1f}\n({int(dv[dv.densidade_nominal == d].E_nominal.iloc[0])})" for d in dens]
            ax.set_xticklabels(rot, fontsize=7)
            ax.set_title(f"|V| = {v}", fontsize=10, color="#1a1a19")
            ax.set_xlabel("densidade nominal D (|E|)", fontsize=9, color="#55554f")
            ax.set_ylabel("tempo de execução (ms)", fontsize=9, color="#55554f")
            estilo_eixo(ax)
        legenda(fig, reps)
        fig.suptitle(f"{alg}: tempo de execução por representação e densidade", y=1.07, fontsize=11)
        fig.tight_layout()
        salvar(fig, os.path.join(saida, "boxplot_" + alg.lower().replace("-", "_")))


def boxplots_hipotese(df, saida):
    reps = sorted(df.representacao.unique())
    for alg, da in df.groupby("algoritmo"):
        da = da[da.classe.notna()]
        vs = sorted(da.V.unique())
        fig, axes = plt.subplots(1, len(vs), figsize=(3.6 * len(vs), 3.6), squeeze=False)
        for ax, v in zip(axes[0], vs):
            dv = da[da.V == v]
            classes = ["Ɛ (esparso)", "Ɗ (denso)"]
            dados = {r: [dv[(dv.representacao == r) & (dv.classe == c)].tempo_ms.values for c in classes] for r in reps}
            caixas(ax, dados, [0, 1], reps, 0.36)
            ax.set_xticks([0, 1])
            ax.set_xticklabels(classes)
            ax.set_title(f"|V| = {v}", fontsize=10)
            ax.set_ylabel("tempo de execução (ms)", fontsize=9, color="#55554f")
            estilo_eixo(ax)
        legenda(fig, reps)
        fig.suptitle(f"{alg}: Fator A (LA x MA) e Fator B (Ɛ x Ɗ)", y=1.08, fontsize=11)
        fig.tight_layout()
        salvar(fig, os.path.join(saida, "boxplot_hipotese_" + alg.lower().replace("-", "_")))


def grafico_memoria(mem, saida):
    if mem is None or mem.empty:
        return
    mem = mem.sort_values(["V", "E_efetivo"])
    rotulos = [f"{v}\n{d:.1f}" for v, d in zip(mem[mem.representacao == "LA"].V, mem[mem.representacao == "LA"].densidade_nominal)]
    x = np.arange(len(rotulos))
    fig, ax = plt.subplots(figsize=(10, 3.6))
    for i, r in enumerate(["LA", "MA"]):
        y = mem[mem.representacao == r].memoria_MB.values
        ax.bar(x + (i - 0.5) * 0.4, y, width=0.38, color=COR[r], hatch=HACHURA[r], edgecolor="white", label=REP_NOME[r])
    ax.set_xticks(x)
    ax.set_xticklabels(rotulos, fontsize=7)
    ax.set_xlabel("|V| e densidade nominal", fontsize=9, color="#55554f")
    ax.set_ylabel("memória do grafo (MB)", fontsize=9, color="#55554f")
    ax.legend(frameon=False, fontsize=9)
    estilo_eixo(ax)
    ax.set_title("Memória ocupada pela estrutura do grafo", fontsize=11)
    fig.tight_layout()
    salvar(fig, os.path.join(saida, "memoria"))


def resumo(df, saida):
    r = (df.groupby(["algoritmo", "representacao", "V", "densidade_nominal", "E_nominal", "E_efetivo"])
         .tempo_ms.agg(n="count", media="mean", desvio="std", mediana="median", minimo="min", maximo="max").reset_index())
    r["cv_%"] = 100 * r.desvio / r.media
    r.to_csv(os.path.join(saida, "resumo.csv"), index=False, float_format="%.4f")

    linhas = [r"\begin{table}[htbp]", r"\centering", r"\small",
              r"\caption{Tempo médio de execução (ms) e desvio padrão por configuração}",
              r"\label{tab:resumo}", r"\begin{tabular}{rrr|rr|rr}", r"\hline",
              r" & & & \multicolumn{2}{c|}{Bellman-Ford} & \multicolumn{2}{c}{Dijkstra} \\",
              r"$|V|$ & $D$ & $|E|$ & LA & MA & LA & MA \\", r"\hline"]
    piv = r.pivot_table(index=["V", "densidade_nominal", "E_nominal"], columns=["algoritmo", "representacao"],
                        values=["media", "desvio"])
    for (v, d, e), lin in piv.iterrows():
        cel = []
        for alg in ("Bellman-Ford", "Dijkstra"):
            for rep in ("LA", "MA"):
                try:
                    cel.append(f"{lin[('media', alg, rep)]:.3f} $\\pm$ {lin[('desvio', alg, rep)]:.3f}")
                except KeyError:
                    cel.append("--")
        linhas.append(f"{v} & {d:.1f} & {int(e)} & " + " & ".join(cel) + r" \\")
    linhas += [r"\hline", r"\end{tabular}", r"\end{table}"]
    with open(os.path.join(saida, "tabela_resumo.tex"), "w", encoding="utf-8") as f:
        f.write("\n".join(linhas) + "\n")
    return r


def anova_dois_fatores(sub):
    """ANOVA de dois fatores com interação (A = representação, B = classe), delineamento balanceado."""
    y = sub.tempo_ms.values
    a = sub.representacao.values
    b = sub.classe.values
    la, lb = sorted(set(a)), sorted(set(b))
    mg = y.mean()
    cel = {(i, j): y[(a == i) & (b == j)] for i in la for j in lb}
    n = min(len(c) for c in cel.values())
    if n < 2 or any(len(c) != n for c in cel.values()):
        return None
    ma = {i: y[a == i].mean() for i in la}
    mb = {j: y[b == j].mean() for j in lb}
    ss_a = len(lb) * n * sum((ma[i] - mg) ** 2 for i in la)
    ss_b = len(la) * n * sum((mb[j] - mg) ** 2 for j in lb)
    ss_ab = n * sum((cel[i, j].mean() - ma[i] - mb[j] + mg) ** 2 for i in la for j in lb)
    ss_e = sum(((c - c.mean()) ** 2).sum() for c in cel.values())
    gl_a, gl_b, gl_ab, gl_e = len(la) - 1, len(lb) - 1, (len(la) - 1) * (len(lb) - 1), len(la) * len(lb) * (n - 1)
    mse = ss_e / gl_e
    res = {}
    for nome, ss, gl in (("A (representação)", ss_a, gl_a), ("B (tipo de grafo)", ss_b, gl_b), ("A x B (interação)", ss_ab, gl_ab)):
        f = (ss / gl) / mse if mse > 0 else np.inf
        res[nome] = (f, gl, gl_e, stats.f.sf(f, gl, gl_e))
    return res


def comparar(x, y):
    t = stats.ttest_ind(x, y, equal_var=False)
    u = stats.mannwhitneyu(x, y, alternative="two-sided")
    return t.pvalue, u.pvalue


def testes(df, alfa, saida):
    out, linhas = [], []
    p = out.append
    p("TESTES DE HIPÓTESE - TP2 (alfa = %.3f)" % alfa)
    p("Fator A: representação (A1 = LA, A2 = MA) | Fator B: tipo de grafo (B1 = Ɛ esparso, B2 = Ɗ denso)")
    p("Para cada comparação: teste t de Welch (médias) e Mann-Whitney U (não paramétrico, não supõe normalidade).")
    p("Normalidade de cada grupo: Shapiro-Wilk. Se algum grupo não for normal, prefira a conclusão do Mann-Whitney.")
    p("H0' (Fator A):  (mu_Ɛ(LA) ≈ mu_Ɛ(MA)) ∧ (mu_Ɗ(LA) ≈ mu_Ɗ(MA))  -> rejeitada se QUALQUER termo for rejeitado")
    p("H0'' (Fator B): (mu_Ɛ(LA) ≈ mu_Ɗ(LA)) ∧ (mu_Ɛ(MA) ≈ mu_Ɗ(MA))  -> rejeitada se QUALQUER termo for rejeitado")
    p("")
    d = df[df.classe.notna()]
    for (alg, v), sub in d.groupby(["algoritmo", "V"]):
        p("=" * 90)
        p(f"{alg} | |V| = {v}")
        g = {(r, c): sub[(sub.representacao == r) & (sub.classe == c)].tempo_ms.values
             for r in ("LA", "MA") for c in ("Ɛ (esparso)", "Ɗ (denso)")}
        for (r, c), x in g.items():
            sw = stats.shapiro(x).pvalue if len(x) >= 3 else float("nan")
            p(f"   {c:12s} {r}: n={len(x):3d}  média={x.mean():12.4f} ms  desvio={x.std(ddof=1):10.4f}  "
              f"mediana={np.median(x):12.4f}  Shapiro p={sw:.4f}{'' if sw > alfa else ' (não normal)'}")
        rej_a_t = rej_a_u = rej_b_t = rej_b_u = False
        p("  Fator A (LA x MA):")
        for c in ("Ɛ (esparso)", "Ɗ (denso)"):
            pt, pu = comparar(g["LA", c], g["MA", c])
            rej_a_t |= pt < alfa
            rej_a_u |= pu < alfa
            razao = g["MA", c].mean() / g["LA", c].mean()
            p(f"     {c:12s}: p(t Welch)={pt:.3e}  p(Mann-Whitney)={pu:.3e}  média MA/LA = {razao:.2f}x")
            linhas.append([alg, v, "A", c, "LA x MA", pt, pu, razao])
        p("  Fator B (Ɛ x Ɗ):")
        for r in ("LA", "MA"):
            pt, pu = comparar(g[r, "Ɛ (esparso)"], g[r, "Ɗ (denso)"])
            rej_b_t |= pt < alfa
            rej_b_u |= pu < alfa
            razao = g[r, "Ɗ (denso)"].mean() / g[r, "Ɛ (esparso)"].mean()
            p(f"     {r:12s}: p(t Welch)={pt:.3e}  p(Mann-Whitney)={pu:.3e}  média Ɗ/Ɛ = {razao:.2f}x")
            linhas.append([alg, v, "B", r, "Ɛ x Ɗ", pt, pu, razao])
        p(f"  => H0' (Fator A):  {'REJEITADA' if rej_a_t else 'não rejeitada'} pelo t de Welch; "
          f"{'REJEITADA' if rej_a_u else 'não rejeitada'} pelo Mann-Whitney")
        p(f"  => H0'' (Fator B): {'REJEITADA' if rej_b_t else 'não rejeitada'} pelo t de Welch; "
          f"{'REJEITADA' if rej_b_u else 'não rejeitada'} pelo Mann-Whitney")
        an = anova_dois_fatores(sub)
        if an:
            p("  ANOVA de 2 fatores (tempo em ms):")
            for nome, (f, g1, g2, pv) in an.items():
                p(f"     {nome:20s} F({g1},{g2}) = {f:12.3f}   p = {pv:.3e}{'  *' if pv < alfa else ''}")
        p("")
    with open(os.path.join(saida, "testes_hipotese.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(out) + "\n")
    pd.DataFrame(linhas, columns=["algoritmo", "V", "fator", "nivel_fixo", "comparacao", "p_t_welch", "p_mann_whitney",
                                  "razao_medias"]).to_csv(os.path.join(saida, "testes_hipotese.csv"), index=False)
    return "\n".join(out)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("pasta", nargs="?", default="resultados")
    ap.add_argument("--esparso", nargs="+", type=float, default=[0.2, 0.4],
                    help="densidades nominais consideradas ESPARSAS (padrão: 0.2 0.4)")
    ap.add_argument("--denso", nargs="+", type=float, default=[0.8, 1.0],
                    help="densidades nominais consideradas DENSAS (padrão: 0.8 1.0)")
    ap.add_argument("--alfa", type=float, default=0.05)
    a = ap.parse_args()

    arq = os.path.join(a.pasta, "tempos.csv")
    if not os.path.exists(arq):
        sys.exit(f"Arquivo {arq} não encontrado. Rode antes: java -cp out app.Main experimento --saida {a.pasta}")
    df = pd.read_csv(arq)
    df["densidade_nominal"] = df.densidade_nominal.round(1)
    df["classe"] = None
    df.loc[df.densidade_nominal.isin(a.esparso), "classe"] = "Ɛ (esparso)"
    df.loc[df.densidade_nominal.isin(a.denso), "classe"] = "Ɗ (denso)"

    saida = os.path.join(a.pasta, "analise")
    os.makedirs(saida, exist_ok=True)
    plt.rcParams.update({"font.family": "DejaVu Sans"})

    boxplots_por_densidade(df, saida)
    boxplots_hipotese(df, saida)
    mem_arq = os.path.join(a.pasta, "memoria.csv")
    grafico_memoria(pd.read_csv(mem_arq) if os.path.exists(mem_arq) else None, saida)
    r = resumo(df, saida)
    texto = testes(df, a.alfa, saida)

    with pd.option_context("display.width", 160, "display.max_rows", 200):
        print(r[["algoritmo", "representacao", "V", "densidade_nominal", "n", "media", "desvio", "mediana"]].to_string(index=False))
    print()
    print(texto)
    print(f"\nArquivos gerados em: {os.path.abspath(saida)}")
    print(f"Classificação usada: Ɛ = D em {a.esparso} | Ɗ = D em {a.denso} | demais densidades só aparecem nos boxplots gerais.")


if __name__ == "__main__":
    main()
