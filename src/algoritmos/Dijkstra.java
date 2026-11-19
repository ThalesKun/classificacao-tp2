package algoritmos;

import grafo.Edge;
import grafo.IGraph;

/**
 * DIJKSTRA(G, w, s) (CLRS / slides). Grafo dirigido ponderado com pesos NÃO negativos.
 * Fila de prioridade mínima (heap binário) com DIMINUI-CHAVE.
 * Tempo: O((V + E) lg V) com LA; O(V^2 + E lg V) com MA (cada Adj[u] custa Theta(V)).
 */
public final class Dijkstra {

    private Dijkstra() {}

    public static CaminhosMinimos executar(IGraph g, int s) {
        int n = g.numVertices();
        double[] d = new double[n];
        int[] pi = new int[n];
        CaminhosMinimos.inicializaOrigemUnica(d, pi, s);         // 1
        boolean[] emS = new boolean[n];                          // 2  S = Ø
        FilaPrioridadeMinima q = new FilaPrioridadeMinima(n);    // 3  Q = Ø
        for (int u = 0; u < n; u++) q.insere(u, d[u]);           // 4-5
        while (!q.vazia()) {                                     // 6
            int u = q.extraiMin();                               // 7
            emS[u] = true;                                       // 8  S = S ∪ {u}
            for (Edge e : g.adj(u)) {                            // 9
                double w = e.getWeight();
                if (w < 0) {
                    throw new IllegalArgumentException("Dijkstra exige pesos não negativos; aresta " + e + " tem peso negativo");
                }
                int v = e.getV().getId();
                if (CaminhosMinimos.relaxa(d, pi, u, v, w)) {    // 10-11
                    q.diminuiChave(v, d[v]);                     // 12
                }
            }
        }
        return new CaminhosMinimos("Dijkstra", s, d, pi, true);
    }
}
