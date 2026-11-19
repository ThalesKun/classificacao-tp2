package algoritmos;

/**
 * Floresta de conjuntos disjuntos com as heurísticas "união pelo posto" e
 * "compressão de caminho" (slides de AGM). Usada pelo algoritmo de Kruskal.
 */
public final class ConjuntosDisjuntos {

    private final int[] pai;
    private final int[] posto;

    public ConjuntosDisjuntos(int n) {
        pai = new int[n];
        posto = new int[n];
    }

    /** CRIA-CONJUNTO(x). */
    public void criaConjunto(int x) {
        pai[x] = x;
        posto[x] = 0;
    }

    /** ENCONTRA-CONJUNTO(x) com compressão de caminho. */
    public int encontraConjunto(int x) {
        int r = x;
        while (pai[r] != r) r = pai[r];
        while (pai[x] != r) {          // compressão de caminho (versão iterativa)
            int p = pai[x];
            pai[x] = r;
            x = p;
        }
        return r;
    }

    /** UNIÃO(x, y) pelo posto. */
    public void uniao(int x, int y) {
        liga(encontraConjunto(x), encontraConjunto(y));
    }

    private void liga(int x, int y) {
        if (x == y) return;
        if (posto[x] > posto[y]) {
            pai[y] = x;
        } else {
            pai[x] = y;
            if (posto[x] == posto[y]) posto[y]++;
        }
    }
}
