package algoritmos;

import grafo.Edge;
import grafo.GraphType;
import grafo.IGraph;

import java.util.ArrayList;
import java.util.List;

/**
 * AGM-PRIM(G, w, r) (CLRS / slides). Grafo NÃO-DIRIGIDO e ponderado; representação de aula: LA.
 * Fila de prioridade mínima (heap binário) com DIMINUI-CHAVE.
 * Tempo: O(E lg V) com LA; O(V^2 + E lg V) com MA.
 */
public final class Prim {

    private Prim() {}

    public static ArvoreGeradora executar(IGraph g, int r) {
        if (g.type() != GraphType.UNDIRECTED) {
            throw new IllegalArgumentException("Prim exige grafo NÃO-DIRIGIDO ponderado");
        }
        int n = g.numVertices();
        double[] chave = new double[n];
        int[] pi = new int[n];
        Edge[] arestaPi = new Edge[n];
        for (int u = 0; u < n; u++) {                      // 1-3
            chave[u] = Double.POSITIVE_INFINITY;
            pi[u] = -1;
        }
        chave[r] = 0;                                      // 4
        FilaPrioridadeMinima q = new FilaPrioridadeMinima(n); // 5
        for (int u = 0; u < n; u++) q.insere(u, chave[u]);  // 6-7

        List<Edge> a = new ArrayList<>();
        while (!q.vazia()) {                                // 8
            int u = q.extraiMin();                          // 9
            if (pi[u] != -1) a.add(arestaPi[u]);            // aresta (u.pi, u) entra em A
            for (Edge e : g.adj(u)) {                       // 10
                int v = e.getV().getId();
                double w = e.getWeight();
                if (q.contem(v) && w < chave[v]) {          // 11
                    pi[v] = u;                              // 12
                    chave[v] = w;                           // 13
                    arestaPi[v] = e;
                    q.diminuiChave(v, w);                   // 14
                }
            }
        }
        // A = {(v.pi, v) : v ∈ V - {r}}  (arestas no sentido pai -> filho)
        return new ArvoreGeradora(a, n);
    }
}
